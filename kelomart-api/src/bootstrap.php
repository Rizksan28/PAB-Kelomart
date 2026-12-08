<?php
// Konfigurasi, koneksi database, dan fungsi bantu umum.
declare(strict_types=1);

date_default_timezone_set('Asia/Jakarta');

const TOKEN_TTL_DAYS = 7;
const MAX_UPLOAD_BYTES = 2 * 1024 * 1024;

function env(string $key, string $default): string
{
    $v = getenv($key);
    return $v === false ? $default : $v;
}

function db(): PDO
{
    static $pdo = null;
    if ($pdo === null) {
        $dsn = sprintf(
            'mysql:host=%s;port=%s;dbname=%s;charset=utf8mb4',
            env('DB_HOST', '127.0.0.1'),
            env('DB_PORT', '3306'),
            env('DB_NAME', 'kelomart')
        );
        $pdo = new PDO($dsn, env('DB_USER', 'root'), env('DB_PASS', ''), [
            PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
            PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
            PDO::ATTR_EMULATE_PREPARES => false,
        ]);
        $pdo->exec("SET time_zone = '+07:00'");
    }
    return $pdo;
}

/** Hentikan eksekusi dengan respons JSON seragam: {success, message, data}. */
function respond(int $status, bool $success, string $message, $data = null): void
{
    http_response_code($status);
    header('Content-Type: application/json; charset=utf-8');
    echo json_encode(
        ['success' => $success, 'message' => $message, 'data' => $data],
        JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES
    );
    exit;
}

function ok($data = null, string $message = 'OK', int $status = 200): void
{
    respond($status, true, $message, $data);
}

function fail(int $status, string $message, $errors = null): void
{
    respond($status, false, $message, $errors);
}

/** Body request: JSON atau form (multipart / urlencoded). */
function input(): array
{
    static $cache = null;
    if ($cache !== null) {
        return $cache;
    }
    $raw = file_get_contents('php://input');
    $decoded = $raw !== '' && $raw !== false ? json_decode($raw, true) : null;
    $cache = is_array($decoded) ? $decoded : $_POST;
    return $cache;
}

function base_url(): string
{
    $scheme = (!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] !== 'off') ? 'https' : 'http';
    return $scheme . '://' . ($_SERVER['HTTP_HOST'] ?? 'localhost');
}

function image_url(?string $path): ?string
{
    return $path ? rtrim(base_url(), '/') . '/uploads/' . $path : null;
}

// ---------- Validasi ----------

function require_fields(array $in, array $fields): void
{
    $errors = [];
    foreach ($fields as $f) {
        if (!isset($in[$f]) || (is_string($in[$f]) && trim($in[$f]) === '')) {
            $errors[$f] = "$f wajib diisi";
        }
    }
    if ($errors) {
        fail(422, 'Validasi gagal', $errors);
    }
}

function int_in(array $in, string $key, int $min = 0): int
{
    if (!isset($in[$key]) || filter_var($in[$key], FILTER_VALIDATE_INT) === false || (int)$in[$key] < $min) {
        fail(422, 'Validasi gagal', [$key => "$key harus berupa angka bulat >= $min"]);
    }
    return (int)$in[$key];
}

// ---------- Autentikasi token ----------

function bearer_token(): ?string
{
    $h = $_SERVER['HTTP_AUTHORIZATION'] ?? $_SERVER['REDIRECT_HTTP_AUTHORIZATION'] ?? '';
    if ($h === '' && function_exists('getallheaders')) {
        foreach (getallheaders() as $k => $v) {
            if (strtolower($k) === 'authorization') {
                $h = $v;
            }
        }
    }
    return preg_match('/^Bearer\s+(\S+)$/i', $h, $m) ? $m[1] : null;
}

function issue_token(int $userId): string
{
    $token = bin2hex(random_bytes(32));
    $stmt = db()->prepare(
        'INSERT INTO api_tokens (user_id, token_hash, expires_at) VALUES (?, ?, DATE_ADD(NOW(), INTERVAL ? DAY))'
    );
    $stmt->execute([$userId, hash('sha256', $token), TOKEN_TTL_DAYS]);
    return $token;
}

/** Wajib login. $role: 'admin' | 'customer' | null (keduanya). */
function auth(?string $role = null): array
{
    $token = bearer_token();
    if (!$token) {
        fail(401, 'Token tidak ditemukan, silakan login');
    }
    $stmt = db()->prepare(
        'SELECT u.id, u.name, u.email, u.role FROM api_tokens t
         JOIN users u ON u.id = t.user_id
         WHERE t.token_hash = ? AND t.expires_at > NOW()'
    );
    $stmt->execute([hash('sha256', $token)]);
    $user = $stmt->fetch();
    if (!$user) {
        fail(401, 'Token tidak valid atau kedaluwarsa');
    }
    if ($role !== null && $user['role'] !== $role) {
        fail(403, 'Akses ditolak untuk peran Anda');
    }
    return $user;
}

// ---------- Router ----------

final class Router
{
    private array $routes = [];

    public function add(string $method, string $pattern, callable $handler): void
    {
        $regex = '#^' . preg_replace('#\{(\w+)\}#', '(?P<$1>[^/]+)', $pattern) . '$#';
        $this->routes[] = [$method, $regex, $handler];
    }

    public function dispatch(string $method, string $path): void
    {
        $pathMatched = false;
        foreach ($this->routes as [$m, $regex, $handler]) {
            if (preg_match($regex, $path, $matches)) {
                $pathMatched = true;
                if ($m === $method) {
                    $params = array_filter($matches, 'is_string', ARRAY_FILTER_USE_KEY);
                    $handler($params);
                    return;
                }
            }
        }
        $pathMatched ? fail(405, 'Method tidak diizinkan') : fail(404, 'Endpoint tidak ditemukan');
    }
}
