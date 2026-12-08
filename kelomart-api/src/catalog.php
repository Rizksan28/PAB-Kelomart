<?php
declare(strict_types=1);

/** Ubah satu baris produk dari DB menjadi bentuk respons API. */
function shape_product(array $p, array $options = []): array
{
    return [
        'id' => (int)$p['id'],
        'category_id' => (int)$p['category_id'],
        'category_name' => $p['category_name'] ?? null,
        'name' => $p['name'],
        'description' => $p['description'],
        'price' => (int)$p['price'],
        'stock' => (int)$p['stock'],
        'stock_min' => (int)$p['stock_min'],
        'is_available' => (bool)$p['is_available'],
        'is_low_stock' => (int)$p['stock'] <= (int)$p['stock_min'],
        'image_url' => image_url($p['image_path']),
        'options' => $options,
    ];
}

function options_for(array $productIds): array
{
    if (!$productIds) {
        return [];
    }
    $in = implode(',', array_fill(0, count($productIds), '?'));
    $stmt = db()->prepare("SELECT id, product_id, type, name, extra_price FROM product_options WHERE product_id IN ($in) ORDER BY type, id");
    $stmt->execute($productIds);
    $map = [];
    foreach ($stmt->fetchAll() as $o) {
        $map[(int)$o['product_id']][] = [
            'id' => (int)$o['id'],
            'type' => $o['type'],
            'name' => $o['name'],
            'extra_price' => (int)$o['extra_price'],
        ];
    }
    return $map;
}

function find_product(int $id): array
{
    $stmt = db()->prepare(
        'SELECT p.*, c.name AS category_name FROM products p JOIN categories c ON c.id = p.category_id WHERE p.id = ?'
    );
    $stmt->execute([$id]);
    $p = $stmt->fetch();
    if (!$p) {
        fail(404, 'Produk tidak ditemukan');
    }
    return shape_product($p, options_for([$id])[$id] ?? []);
}

function validated_product_fields(array $in, bool $partial = false): array
{
    if (!$partial) {
        require_fields($in, ['name', 'category_id', 'price', 'stock']);
    }
    $f = [];
    if (isset($in['name'])) {
        $f['name'] = trim((string)$in['name']);
        if ($f['name'] === '' || mb_strlen($f['name']) > 120) {
            fail(422, 'Validasi gagal', ['name' => 'Nama wajib diisi, maksimal 120 karakter']);
        }
    }
    if (isset($in['category_id'])) {
        $f['category_id'] = int_in($in, 'category_id', 1);
        $c = db()->prepare('SELECT id FROM categories WHERE id = ?');
        $c->execute([$f['category_id']]);
        if (!$c->fetch()) {
            fail(422, 'Validasi gagal', ['category_id' => 'Kategori tidak ditemukan']);
        }
    }
    if (isset($in['price'])) {
        $f['price'] = int_in($in, 'price', 0);
    }
    if (isset($in['stock'])) {
        $f['stock'] = int_in($in, 'stock', 0);
    }
    if (isset($in['stock_min'])) {
        $f['stock_min'] = int_in($in, 'stock_min', 0);
    }
    if (array_key_exists('description', $in)) {
        $f['description'] = $in['description'] === null ? null : trim((string)$in['description']);
    }
    if (isset($in['is_available'])) {
        $f['is_available'] = filter_var($in['is_available'], FILTER_VALIDATE_BOOLEAN) ? 1 : 0;
    }
    return $f;
}

function save_options(int $productId, $options): void
{
    if (!is_array($options)) {
        return;
    }
    db()->prepare('DELETE FROM product_options WHERE product_id = ?')->execute([$productId]);
    $ins = db()->prepare('INSERT INTO product_options (product_id, type, name, extra_price) VALUES (?, ?, ?, ?)');
    foreach ($options as $o) {
        $type = $o['type'] ?? '';
        $name = trim((string)($o['name'] ?? ''));
        if (!in_array($type, ['rasa', 'ukuran'], true) || $name === '') {
            fail(422, 'Validasi gagal', ['options' => "Opsi harus punya type 'rasa'/'ukuran' dan name"]);
        }
        $ins->execute([$productId, $type, $name, max(0, (int)($o['extra_price'] ?? 0))]);
    }
}

function register_catalog_routes(Router $r): void
{
    // ---------- Kategori ----------
    $r->add('GET', '/categories', function () {
        auth();
        $rows = db()->query(
            'SELECT c.id, c.name, COUNT(p.id) AS product_count
             FROM categories c LEFT JOIN products p ON p.category_id = c.id
             GROUP BY c.id, c.name ORDER BY c.id'
        )->fetchAll();
        ok(array_map(fn($c) => ['id' => (int)$c['id'], 'name' => $c['name'], 'product_count' => (int)$c['product_count']], $rows));
    });

    $r->add('POST', '/categories', function () {
        auth('admin');
        $in = input();
        require_fields($in, ['name']);
        $name = trim((string)$in['name']);
        try {
            db()->prepare('INSERT INTO categories (name) VALUES (?)')->execute([$name]);
        } catch (PDOException $e) {
            fail(409, 'Nama kategori sudah ada', ['name' => 'Nama kategori sudah ada']);
        }
        ok(['id' => (int)db()->lastInsertId(), 'name' => $name], 'Kategori ditambahkan', 201);
    });

    $r->add('PUT', '/categories/{id}', function ($p) {
        auth('admin');
        $in = input();
        require_fields($in, ['name']);
        try {
            $stmt = db()->prepare('UPDATE categories SET name = ? WHERE id = ?');
            $stmt->execute([trim((string)$in['name']), (int)$p['id']]);
        } catch (PDOException $e) {
            fail(409, 'Nama kategori sudah ada');
        }
        ok(['id' => (int)$p['id'], 'name' => trim((string)$in['name'])], 'Kategori diperbarui');
    });

    $r->add('DELETE', '/categories/{id}', function ($p) {
        auth('admin');
        $c = db()->prepare('SELECT COUNT(*) FROM products WHERE category_id = ?');
        $c->execute([(int)$p['id']]);
        if ((int)$c->fetchColumn() > 0) {
            fail(409, 'Kategori masih dipakai produk, pindahkan atau hapus produknya dahulu');
        }
        $stmt = db()->prepare('DELETE FROM categories WHERE id = ?');
        $stmt->execute([(int)$p['id']]);
        $stmt->rowCount() ? ok(null, 'Kategori dihapus') : fail(404, 'Kategori tidak ditemukan');
    });

    // ---------- Produk ----------
    // GET /api/products?search=&category_id=&available=1
    $r->add('GET', '/products', function () {
        auth();
        $where = [];
        $args = [];
        if (!empty($_GET['search'])) {
            $where[] = 'p.name LIKE ?';
            $args[] = '%' . $_GET['search'] . '%';
        }
        if (!empty($_GET['category_id'])) {
            $where[] = 'p.category_id = ?';
            $args[] = (int)$_GET['category_id'];
        }
        if (!empty($_GET['available'])) {
            $where[] = 'p.is_available = 1 AND p.stock > 0';
        }
        $sql = 'SELECT p.*, c.name AS category_name FROM products p JOIN categories c ON c.id = p.category_id'
            . ($where ? ' WHERE ' . implode(' AND ', $where) : '') . ' ORDER BY p.name';
        $stmt = db()->prepare($sql);
        $stmt->execute($args);
        $rows = $stmt->fetchAll();
        $opts = options_for(array_map(fn($r) => (int)$r['id'], $rows));
        ok(array_map(fn($p) => shape_product($p, $opts[(int)$p['id']] ?? []), $rows));
    });

    // Daftar stok menipis (admin). Harus didaftarkan sebelum /products/{id}.
    $r->add('GET', '/products/low-stock', function () {
        auth('admin');
        $rows = db()->query(
            'SELECT p.*, c.name AS category_name FROM products p JOIN categories c ON c.id = p.category_id
             WHERE p.stock <= p.stock_min ORDER BY p.stock ASC, p.name'
        )->fetchAll();
        ok(array_map(fn($p) => shape_product($p), $rows));
    });

    $r->add('GET', '/products/{id}', function ($p) {
        auth();
        ok(find_product((int)$p['id']));
    });

    $r->add('POST', '/products', function () {
        auth('admin');
        $in = input();
        $f = validated_product_fields($in);
        $f += ['description' => null, 'stock_min' => 5, 'is_available' => 1];
        $cols = array_keys($f);
        $stmt = db()->prepare(
            'INSERT INTO products (' . implode(',', $cols) . ') VALUES (' . implode(',', array_fill(0, count($cols), '?')) . ')'
        );
        $stmt->execute(array_values($f));
        $id = (int)db()->lastInsertId();
        save_options($id, $in['options'] ?? null);
        ok(find_product($id), 'Produk ditambahkan', 201);
    });

    $r->add('PUT', '/products/{id}', function ($p) {
        auth('admin');
        $id = (int)$p['id'];
        find_product($id);
        $in = input();
        $f = validated_product_fields($in, true);
        if ($f) {
            $set = implode(', ', array_map(fn($c) => "$c = ?", array_keys($f)));
            db()->prepare("UPDATE products SET $set WHERE id = ?")->execute([...array_values($f), $id]);
        }
        save_options($id, $in['options'] ?? null);
        ok(find_product($id), 'Produk diperbarui');
    });

    $r->add('DELETE', '/products/{id}', function ($p) {
        auth('admin');
        $id = (int)$p['id'];
        $prod = find_product($id);
        try {
            db()->prepare('DELETE FROM products WHERE id = ?')->execute([$id]);
        } catch (PDOException $e) {
            // Produk sudah pernah dipesan: jangan hapus, tandai tidak tersedia.
            db()->prepare('UPDATE products SET is_available = 0 WHERE id = ?')->execute([$id]);
            ok(null, 'Produk sudah punya riwayat pesanan, ditandai tidak tersedia');
        }
        if ($prod['image_url']) {
            $file = __DIR__ . '/../public/uploads/' . basename((string)parse_url($prod['image_url'], PHP_URL_PATH));
            is_file($file) && unlink($file);
        }
        ok(null, 'Produk dihapus');
    });

    // POST /api/products/{id}/image  (multipart, field "image")
    $r->add('POST', '/products/{id}/image', function ($p) {
        auth('admin');
        $id = (int)$p['id'];
        find_product($id);
        if (empty($_FILES['image']) || $_FILES['image']['error'] !== UPLOAD_ERR_OK) {
            fail(422, 'Validasi gagal', ['image' => 'File gambar wajib diunggah (field "image")']);
        }
        $file = $_FILES['image'];
        if ($file['size'] > MAX_UPLOAD_BYTES) {
            fail(422, 'Validasi gagal', ['image' => 'Ukuran gambar maksimal 2 MB']);
        }
        $mime = (new finfo(FILEINFO_MIME_TYPE))->file($file['tmp_name']);
        $ext = ['image/jpeg' => 'jpg', 'image/png' => 'png', 'image/webp' => 'webp'][$mime] ?? null;
        if (!$ext) {
            fail(422, 'Validasi gagal', ['image' => 'Format harus JPG, PNG, atau WEBP']);
        }
        $dir = __DIR__ . '/../public/uploads';
        is_dir($dir) || mkdir($dir, 0775, true);
        $name = "product_{$id}_" . bin2hex(random_bytes(4)) . ".$ext";
        if (!move_uploaded_file($file['tmp_name'], "$dir/$name")) {
            fail(500, 'Gagal menyimpan gambar');
        }
        $old = db()->prepare('SELECT image_path FROM products WHERE id = ?');
        $old->execute([$id]);
        $oldPath = $old->fetchColumn();
        db()->prepare('UPDATE products SET image_path = ? WHERE id = ?')->execute([$name, $id]);
        if ($oldPath && is_file("$dir/$oldPath")) {
            unlink("$dir/$oldPath");
        }
        ok(find_product($id), 'Gambar diunggah');
    });
}
