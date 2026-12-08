<?php
// Front controller. Jalankan dengan:  php -S 0.0.0.0:8000 -t public public/index.php
declare(strict_types=1);

// Server bawaan PHP: biarkan file statis (uploads) dilayani langsung.
if (PHP_SAPI === 'cli-server') {
    $file = __DIR__ . parse_url($_SERVER['REQUEST_URI'], PHP_URL_PATH);
    if (is_file($file)) {
        return false;
    }
}

require __DIR__ . '/../src/bootstrap.php';
require __DIR__ . '/../src/auth.php';
require __DIR__ . '/../src/catalog.php';
require __DIR__ . '/../src/orders.php';
require __DIR__ . '/../src/reports.php';

header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Headers: Authorization, Content-Type');
header('Access-Control-Allow-Methods: GET, POST, PUT, DELETE, OPTIONS');
if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') {
    http_response_code(204);
    exit;
}

set_exception_handler(function (Throwable $e) {
    error_log((string)$e);
    fail(500, 'Terjadi kesalahan pada server');
});

// Ambil path setelah "/api" sehingga juga jalan di subfolder XAMPP.
$uri = parse_url($_SERVER['REQUEST_URI'], PHP_URL_PATH) ?: '/';
$pos = strpos($uri, '/api/');
if ($pos === false) {
    if (rtrim($uri, '/') === '' || preg_match('#/(index\.php)?$#', $uri)) {
        ok(['name' => 'KeloMart API', 'version' => '1.0'], 'API berjalan');
    }
    fail(404, 'Endpoint tidak ditemukan');
}
$path = rtrim(substr($uri, $pos + 4), '/') ?: '/';

$router = new Router();
register_auth_routes($router);
register_catalog_routes($router);
register_order_routes($router);
register_report_routes($router);
$router->dispatch($_SERVER['REQUEST_METHOD'], $path);
