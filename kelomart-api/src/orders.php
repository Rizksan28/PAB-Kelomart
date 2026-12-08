<?php
declare(strict_types=1);

const ORDER_FLOW = [
    'menunggu' => ['diproses', 'dibatalkan'],
    'diproses' => ['siap_diambil', 'dibatalkan'],
    'siap_diambil' => ['selesai', 'dibatalkan'],
    'selesai' => [],
    'dibatalkan' => [],
];

function load_order(int $id, array $user): array
{
    $stmt = db()->prepare(
        'SELECT o.*, u.name AS customer_name FROM orders o JOIN users u ON u.id = o.user_id WHERE o.id = ?'
    );
    $stmt->execute([$id]);
    $o = $stmt->fetch();
    if (!$o || ($user['role'] !== 'admin' && (int)$o['user_id'] !== (int)$user['id'])) {
        fail(404, 'Pesanan tidak ditemukan');
    }
    return shape_order($o, true);
}

function shape_order(array $o, bool $withItems): array
{
    $out = [
        'id' => (int)$o['id'],
        'order_code' => $o['order_code'],
        'customer_name' => $o['customer_name'],
        'total_price' => (int)$o['total_price'],
        'status' => $o['status'],
        'note' => $o['note'],
        'delivery_method' => $o['delivery_method'],
        'delivery_address' => $o['delivery_address'],
        'delivery_phone' => $o['delivery_phone'],
        'created_at' => $o['created_at'],
        'updated_at' => $o['updated_at'],
    ];
    $items = db()->prepare(
        'SELECT product_id, product_name, options_text, note, quantity, unit_price FROM order_items WHERE order_id = ? ORDER BY id'
    );
    $items->execute([(int)$o['id']]);
    $rows = $items->fetchAll();
    $out['item_count'] = array_sum(array_map(fn($i) => (int)$i['quantity'], $rows));
    if ($withItems) {
        $out['items'] = array_map(fn($i) => [
            'product_id' => (int)$i['product_id'],
            'product_name' => $i['product_name'],
            'options_text' => $i['options_text'],
            'note' => $i['note'],
            'quantity' => (int)$i['quantity'],
            'unit_price' => (int)$i['unit_price'],
            'subtotal' => (int)$i['quantity'] * (int)$i['unit_price'],
        ], $rows);
    }
    return $out;
}

/** Kembalikan stok semua item pesanan (dipakai saat dibatalkan). */
function restore_stock(int $orderId): void
{
    db()->prepare(
        'UPDATE products p JOIN order_items i ON i.product_id = p.id
         SET p.stock = p.stock + i.quantity WHERE i.order_id = ?'
    )->execute([$orderId]);
}

function create_order(array $user): void
{
    $in = input();
    $items = $in['items'] ?? null;
    if (!is_array($items) || count($items) === 0) {
        fail(422, 'Validasi gagal', ['items' => 'Keranjang tidak boleh kosong']);
    }
    $method = trim((string)($in['delivery_method'] ?? '')) ?: 'ambil_di_toko';
    $addr = null;
    $phone = null;
    if ($method === 'gosend') {
        $addr = trim((string)($in['delivery_address'] ?? ''));
        $phone = str_replace([' ', '-'], '', trim((string)($in['delivery_phone'] ?? '')));
        $errs = [];
        if (mb_strlen($addr) < 10 || mb_strlen($addr) > 255) {
            $errs['delivery_address'] = 'Alamat pengiriman wajib diisi lengkap (10-255 karakter)';
        }
        if (!preg_match('/^(\+62|62|0)8[0-9]{7,12}$/', $phone)) {
            $errs['delivery_phone'] = 'Nomor HP penerima tidak valid';
        }
        if ($errs) {
            fail(422, 'Validasi gagal', $errs);
        }
    } elseif ($method !== 'ambil_di_toko') {
        fail(422, 'Validasi gagal', ['delivery_method' => "Metode harus 'ambil_di_toko' atau 'gosend'"]);
    }
    $pdo = db();
    $pdo->beginTransaction();
    try {
        $total = 0;
        $lines = [];
        foreach ($items as $idx => $it) {
            $pid = (int)($it['product_id'] ?? 0);
            $qty = (int)($it['quantity'] ?? 0);
            if ($pid < 1 || $qty < 1 || $qty > 99) {
                fail(422, 'Validasi gagal', ["items.$idx" => 'product_id dan quantity (1-99) wajib valid']);
            }
            // Kunci baris produk agar dua pesanan serentak tidak menjual stok yang sama.
            $s = $pdo->prepare('SELECT * FROM products WHERE id = ? FOR UPDATE');
            $s->execute([$pid]);
            $p = $s->fetch();
            if (!$p) {
                fail(422, 'Validasi gagal', ["items.$idx" => 'Produk tidak ditemukan']);
            }
            if (!$p['is_available']) {
                fail(409, "Produk '{$p['name']}' sedang tidak tersedia");
            }
            if ((int)$p['stock'] < $qty) {
                fail(409, "Stok '{$p['name']}' tidak cukup (sisa {$p['stock']})");
            }

            $unit = (int)$p['price'];
            $optText = [];
            $optIds = array_values(array_unique(array_map('intval', $it['option_ids'] ?? [])));
            if ($optIds) {
                $in_ = implode(',', array_fill(0, count($optIds), '?'));
                $o = $pdo->prepare("SELECT type, name, extra_price FROM product_options WHERE product_id = ? AND id IN ($in_)");
                $o->execute([$pid, ...$optIds]);
                $found = $o->fetchAll();
                if (count($found) !== count($optIds)) {
                    fail(422, 'Validasi gagal', ["items.$idx" => 'Opsi tidak sesuai dengan produk']);
                }
                $seenTypes = [];
                foreach ($found as $opt) {
                    if (isset($seenTypes[$opt['type']])) {
                        fail(422, 'Validasi gagal', ["items.$idx" => "Hanya boleh satu pilihan {$opt['type']}"]);
                    }
                    $seenTypes[$opt['type']] = true;
                    $unit += (int)$opt['extra_price'];
                    $optText[] = $opt['name'];
                }
            }
            $lines[] = [
                'pid' => $pid, 'name' => $p['name'], 'opt' => $optText ? implode(', ', $optText) : null,
                'note' => isset($it['note']) ? mb_substr(trim((string)$it['note']), 0, 255) : null,
                'qty' => $qty, 'unit' => $unit,
            ];
            $total += $unit * $qty;
            $pdo->prepare('UPDATE products SET stock = stock - ? WHERE id = ?')->execute([$qty, $pid]);
        }

        $pdo->prepare('INSERT INTO orders (user_id, total_price, note, delivery_method, delivery_address, delivery_phone) VALUES (?, ?, ?, ?, ?, ?)')
            ->execute([(int)$user['id'], $total, isset($in['note']) ? mb_substr(trim((string)$in['note']), 0, 255) : null, $method, $addr, $phone]);
        $orderId = (int)$pdo->lastInsertId();
        $code = 'KM' . date('ymd') . str_pad((string)$orderId, 4, '0', STR_PAD_LEFT);
        $pdo->prepare('UPDATE orders SET order_code = ? WHERE id = ?')->execute([$code, $orderId]);

        $ins = $pdo->prepare(
            'INSERT INTO order_items (order_id, product_id, product_name, options_text, note, quantity, unit_price)
             VALUES (?, ?, ?, ?, ?, ?, ?)'
        );
        foreach ($lines as $l) {
            $ins->execute([$orderId, $l['pid'], $l['name'], $l['opt'], $l['note'], $l['qty'], $l['unit']]);
        }
        $pdo->commit();
    } catch (Throwable $e) {
        if ($pdo->inTransaction()) {
            $pdo->rollBack();
        }
        throw $e;
    }
    ok(load_order($orderId, $user), 'Pesanan berhasil dibuat', 201);
}

function register_order_routes(Router $r): void
{
    // POST /api/orders  (customer)
    $r->add('POST', '/orders', function () {
        create_order(auth('customer'));
    });

    // GET /api/orders?status=&date=   customer: milik sendiri, admin: semua
    $r->add('GET', '/orders', function () {
        $user = auth();
        $where = [];
        $args = [];
        if ($user['role'] !== 'admin') {
            $where[] = 'o.user_id = ?';
            $args[] = (int)$user['id'];
        }
        if (!empty($_GET['status']) && isset(ORDER_FLOW[$_GET['status']])) {
            $where[] = 'o.status = ?';
            $args[] = $_GET['status'];
        }
        if (!empty($_GET['date'])) {
            $where[] = 'DATE(o.created_at) = ?';
            $args[] = $_GET['date'];
        }
        $sql = 'SELECT o.*, u.name AS customer_name FROM orders o JOIN users u ON u.id = o.user_id'
            . ($where ? ' WHERE ' . implode(' AND ', $where) : '') . ' ORDER BY o.id DESC LIMIT 200';
        $stmt = db()->prepare($sql);
        $stmt->execute($args);
        ok(array_map(fn($o) => shape_order($o, false), $stmt->fetchAll()));
    });

    $r->add('GET', '/orders/{id}', function ($p) {
        ok(load_order((int)$p['id'], auth()));
    });

    // PUT /api/orders/{id}/status   body: {"status": "diproses"}
    // admin: ikuti alur menunggu > diproses > siap_diambil > selesai (atau dibatalkan)
    // customer: hanya boleh membatalkan pesanan miliknya yang masih "menunggu"
    $r->add('PUT', '/orders/{id}/status', function ($p) {
        $user = auth();
        $id = (int)$p['id'];
        $new = (string)(input()['status'] ?? '');
        if (!isset(ORDER_FLOW[$new])) {
            fail(422, 'Validasi gagal', ['status' => 'Status tidak dikenal']);
        }
        $pdo = db();
        $pdo->beginTransaction();
        $s = $pdo->prepare('SELECT * FROM orders WHERE id = ? FOR UPDATE');
        $s->execute([$id]);
        $o = $s->fetch();
        if (!$o || ($user['role'] !== 'admin' && (int)$o['user_id'] !== (int)$user['id'])) {
            $pdo->rollBack();
            fail(404, 'Pesanan tidak ditemukan');
        }
        if ($user['role'] !== 'admin' && !($new === 'dibatalkan' && $o['status'] === 'menunggu')) {
            $pdo->rollBack();
            fail(403, 'Pelanggan hanya dapat membatalkan pesanan yang masih menunggu konfirmasi');
        }
        if (!in_array($new, ORDER_FLOW[$o['status']], true)) {
            $pdo->rollBack();
            fail(409, "Status tidak dapat diubah dari '{$o['status']}' ke '$new'");
        }
        $pdo->prepare('UPDATE orders SET status = ? WHERE id = ?')->execute([$new, $id]);
        if ($new === 'dibatalkan') {
            restore_stock($id);
        }
        $pdo->commit();
        ok(load_order($id, $user), 'Status pesanan diperbarui');
    });
}
