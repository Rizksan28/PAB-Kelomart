<?php
declare(strict_types=1);

function register_report_routes(Router $r): void
{
    // GET /api/reports/dashboard
    $r->add('GET', '/reports/dashboard', function () {
        auth('admin');
        $pdo = db();

        $today = $pdo->query(
            "SELECT COUNT(*) AS orders, COALESCE(SUM(total_price), 0) AS revenue
             FROM orders WHERE status = 'selesai' AND DATE(created_at) = CURDATE()"
        )->fetch();
        $pending = (int)$pdo->query("SELECT COUNT(*) FROM orders WHERE status = 'menunggu'")->fetchColumn();
        $lowStock = (int)$pdo->query('SELECT COUNT(*) FROM products WHERE stock <= stock_min')->fetchColumn();
        $products = (int)$pdo->query('SELECT COUNT(*) FROM products')->fetchColumn();

        ok([
            'today_revenue' => (int)$today['revenue'],
            'today_transactions' => (int)$today['orders'],
            'pending_orders' => $pending,
            'low_stock_count' => $lowStock,
            'total_products' => $products,
            'best_selling' => best_selling(null, null, 5),
        ]);
    });

    // GET /api/reports/sales?from=YYYY-MM-DD&to=YYYY-MM-DD
    $r->add('GET', '/reports/sales', function () {
        auth('admin');
        $from = $_GET['from'] ?? date('Y-m-d', strtotime('-6 days'));
        $to = $_GET['to'] ?? date('Y-m-d');
        foreach (['from' => $from, 'to' => $to] as $k => $d) {
            $dt = DateTime::createFromFormat('Y-m-d', (string)$d);
            if (!$dt || $dt->format('Y-m-d') !== $d) {
                fail(422, 'Validasi gagal', [$k => 'Format tanggal harus YYYY-MM-DD']);
            }
        }
        if ($from > $to) {
            fail(422, 'Validasi gagal', ['from' => 'Tanggal awal tidak boleh melebihi tanggal akhir']);
        }
        $stmt = db()->prepare(
            "SELECT DATE(created_at) AS date, COUNT(*) AS transactions, SUM(total_price) AS revenue
             FROM orders WHERE status = 'selesai' AND DATE(created_at) BETWEEN ? AND ?
             GROUP BY DATE(created_at) ORDER BY date"
        );
        $stmt->execute([$from, $to]);
        $days = array_map(fn($d) => [
            'date' => $d['date'],
            'transactions' => (int)$d['transactions'],
            'revenue' => (int)$d['revenue'],
        ], $stmt->fetchAll());

        ok([
            'from' => $from,
            'to' => $to,
            'total_revenue' => array_sum(array_column($days, 'revenue')),
            'total_transactions' => array_sum(array_column($days, 'transactions')),
            'days' => $days,
            'best_selling' => best_selling($from, $to, 10),
        ]);
    });
}

function best_selling(?string $from, ?string $to, int $limit): array
{
    $sql = "SELECT i.product_id, i.product_name, SUM(i.quantity) AS sold, SUM(i.quantity * i.unit_price) AS revenue
            FROM order_items i JOIN orders o ON o.id = i.order_id WHERE o.status = 'selesai'";
    $args = [];
    if ($from && $to) {
        $sql .= ' AND DATE(o.created_at) BETWEEN ? AND ?';
        $args = [$from, $to];
    }
    $sql .= ' GROUP BY i.product_id, i.product_name ORDER BY sold DESC, revenue DESC LIMIT ' . (int)$limit;
    $stmt = db()->prepare($sql);
    $stmt->execute($args);
    return array_map(fn($b) => [
        'product_id' => (int)$b['product_id'],
        'product_name' => $b['product_name'],
        'sold' => (int)$b['sold'],
        'revenue' => (int)$b['revenue'],
    ], $stmt->fetchAll());
}
