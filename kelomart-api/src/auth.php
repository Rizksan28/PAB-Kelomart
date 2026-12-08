<?php
declare(strict_types=1);

function register_auth_routes(Router $r): void
{
    // POST /api/auth/register  (selalu menjadi customer)
    $r->add('POST', '/auth/register', function () {
        $in = input();
        require_fields($in, ['name', 'email', 'password']);
        $name = trim((string)$in['name']);
        $email = strtolower(trim((string)$in['email']));
        $password = (string)$in['password'];

        $errors = [];
        if (!filter_var($email, FILTER_VALIDATE_EMAIL)) {
            $errors['email'] = 'Format email tidak valid';
        }
        if (strlen($password) < 6) {
            $errors['password'] = 'Password minimal 6 karakter';
        }
        if (mb_strlen($name) < 2) {
            $errors['name'] = 'Nama minimal 2 karakter';
        }
        if ($errors) {
            fail(422, 'Validasi gagal', $errors);
        }

        $exists = db()->prepare('SELECT id FROM users WHERE email = ?');
        $exists->execute([$email]);
        if ($exists->fetch()) {
            fail(409, 'Email sudah terdaftar', ['email' => 'Email sudah terdaftar']);
        }

        $stmt = db()->prepare('INSERT INTO users (name, email, password_hash, role) VALUES (?, ?, ?, ?)');
        $stmt->execute([$name, $email, password_hash($password, PASSWORD_BCRYPT), 'customer']);
        $id = (int)db()->lastInsertId();

        ok([
            'token' => issue_token($id),
            'user' => ['id' => $id, 'name' => $name, 'email' => $email, 'role' => 'customer'],
        ], 'Registrasi berhasil', 201);
    });

    // POST /api/auth/login
    $r->add('POST', '/auth/login', function () {
        $in = input();
        require_fields($in, ['email', 'password']);
        $stmt = db()->prepare('SELECT id, name, email, role, password_hash FROM users WHERE email = ?');
        $stmt->execute([strtolower(trim((string)$in['email']))]);
        $u = $stmt->fetch();
        if (!$u || !password_verify((string)$in['password'], $u['password_hash'])) {
            fail(401, 'Email atau password salah');
        }
        ok([
            'token' => issue_token((int)$u['id']),
            'user' => ['id' => (int)$u['id'], 'name' => $u['name'], 'email' => $u['email'], 'role' => $u['role']],
        ], 'Login berhasil');
    });

    // POST /api/auth/logout
    $r->add('POST', '/auth/logout', function () {
        auth();
        $stmt = db()->prepare('DELETE FROM api_tokens WHERE token_hash = ?');
        $stmt->execute([hash('sha256', (string)bearer_token())]);
        ok(null, 'Logout berhasil');
    });

    // GET /api/auth/me
    $r->add('GET', '/auth/me', function () {
        $u = auth();
        $u['id'] = (int)$u['id'];
        ok($u);
    });
}
