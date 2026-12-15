-- KeloMart database schema + seed data
-- Import via phpMyAdmin (XAMPP) atau: mysql -u root < database/kelomart.sql

CREATE DATABASE IF NOT EXISTS kelomart CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE kelomart;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS notifications, order_items, orders, product_options, products, categories, api_tokens, users;
SET FOREIGN_KEY_CHECKS = 1;

CREATE TABLE users (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  email VARCHAR(120) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NULL,
  google_sub VARCHAR(64) NULL UNIQUE,
  phone VARCHAR(20) NULL,
  address VARCHAR(255) NULL,
  avatar_path VARCHAR(255) NULL,
  pin_hash VARCHAR(255) NULL,
  pin_failed TINYINT UNSIGNED NOT NULL DEFAULT 0,
  pin_locked_until DATETIME NULL,
  role ENUM('admin','customer') NOT NULL DEFAULT 'customer',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE api_tokens (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id INT UNSIGNED NOT NULL,
  token_hash CHAR(64) NOT NULL UNIQUE,
  expires_at DATETIME NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_tokens_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE categories (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(80) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE products (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  category_id INT UNSIGNED NOT NULL,
  name VARCHAR(120) NOT NULL,
  description TEXT NULL,
  price INT UNSIGNED NOT NULL,
  stock INT UNSIGNED NOT NULL DEFAULT 0,
  stock_min INT UNSIGNED NOT NULL DEFAULT 5,
  image_path VARCHAR(255) NULL,
  is_available TINYINT(1) NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

-- Varian produk, terutama minuman racikan: type 'rasa' atau 'ukuran'
CREATE TABLE product_options (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  product_id INT UNSIGNED NOT NULL,
  type ENUM('rasa','ukuran') NOT NULL,
  name VARCHAR(60) NOT NULL,
  extra_price INT UNSIGNED NOT NULL DEFAULT 0,
  CONSTRAINT fk_options_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE orders (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  order_code VARCHAR(30) NULL UNIQUE,
  user_id INT UNSIGNED NOT NULL,
  total_price INT UNSIGNED NOT NULL,
  status ENUM('menunggu','diproses','siap_diambil','selesai','dibatalkan') NOT NULL DEFAULT 'menunggu',
  note VARCHAR(255) NULL,
  delivery_method ENUM('ambil_di_toko','kurir') NOT NULL DEFAULT 'ambil_di_toko',
  delivery_address VARCHAR(255) NULL,
  delivery_phone VARCHAR(20) NULL,
  payment_method ENUM('tunai','xendit') NOT NULL DEFAULT 'tunai',
  payment_status ENUM('belum_bayar','menunggu_pembayaran','lunas','gagal') NOT NULL DEFAULT 'belum_bayar',
  payment_type VARCHAR(40) NULL,
  payment_id VARCHAR(100) NULL,
  payment_url VARCHAR(255) NULL,
  paid_at DATETIME NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE order_items (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  order_id INT UNSIGNED NOT NULL,
  product_id INT UNSIGNED NOT NULL,
  product_name VARCHAR(120) NOT NULL,
  options_text VARCHAR(160) NULL,
  note VARCHAR(255) NULL,
  quantity INT UNSIGNED NOT NULL,
  unit_price INT UNSIGNED NOT NULL,
  CONSTRAINT fk_items_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
  CONSTRAINT fk_items_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE notifications (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id INT UNSIGNED NOT NULL,
  type ENUM('order_created','order_status','order_new','order_cancelled','low_stock','payment_paid') NOT NULL,
  title VARCHAR(120) NOT NULL,
  body VARCHAR(255) NOT NULL,
  order_id INT UNSIGNED NULL,
  is_read TINYINT(1) NOT NULL DEFAULT 0,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_notif_user (user_id, is_read, id),
  CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------- Seed ----------
-- admin@kelomart.test / admin123  |  budi@kelomart.test / customer123  |  PIN default: 123456
INSERT INTO users (name, email, password_hash, phone, address, pin_hash, role) VALUES
('Pemilik Toko', 'admin@kelomart.test', '$2y$10$Y/PDXaFYtHvDfrBK3pT.g.4T4V.MFlEP8LBZ46wbN2z6SZ4Z2egO.', '081200000001', 'Jl. Merdeka No. 1, Toko KeloMart', '$2a$10$LOBapH.8vbMT.am9kHt2meqWKH.tp0/ZNjbTW8cucQAahLGIso2by', 'admin'),
('Budi Santoso', 'budi@kelomart.test', '$2y$10$d2hrtFqsAwkU4h1jRn2Mj.DFz54zItDTN/zHC3wYzYMxnvlp0jUbG', '081234567890', 'Jl. Melati No. 12, RT 02/03, Kel. Sukamaju', '$2a$10$LOBapH.8vbMT.am9kHt2meqWKH.tp0/ZNjbTW8cucQAahLGIso2by', 'customer');

INSERT INTO categories (name) VALUES
('Snack & Makanan Ringan'), ('Minuman Kemasan'), ('Bahan Masakan'),
('Kebutuhan Rumah Tangga'), ('Minuman Racikan');

INSERT INTO products (category_id, name, description, price, stock, stock_min, image_path) VALUES
(1, 'Keripik Singkong 150g', 'Keripik singkong renyah rasa original.', 9000, 30, 5, 'seed_keripik_singkong.jpg'),
(1, 'Biskuit Kelapa', 'Biskuit kelapa isi 10 keping.', 7500, 24, 5, 'seed_biskuit_kelapa.jpg'),
(1, 'Wafer Cokelat', 'Wafer krim cokelat.', 2500, 3, 5, 'seed_wafer_cokelat.jpg'),
(2, 'Air Mineral 600ml', 'Air mineral kemasan botol.', 3500, 48, 10, 'seed_air_mineral.jpg'),
(2, 'Teh Botol 450ml', 'Teh manis siap minum.', 5000, 20, 6, 'seed_teh_botol.jpg'),
(2, 'Susu UHT Cokelat 200ml', 'Susu UHT rasa cokelat.', 6500, 18, 6, 'seed_susu_uht.jpg'),
(3, 'Minyak Goreng 1L', 'Minyak goreng kemasan pouch.', 18000, 15, 5, 'seed_minyak_goreng.jpg'),
(3, 'Kecap Manis 275ml', 'Kecap manis botol.', 12500, 12, 4, 'seed_kecap_manis.jpg'),
(4, 'Deterjen Bubuk 800g', 'Deterjen bubuk untuk mesin dan tangan.', 22000, 10, 3, 'seed_deterjen_bubuk.jpg'),
(4, 'Pemutih Pakaian 500ml', 'Pemutih cair.', 9500, 8, 3, 'seed_pemutih_pakaian.jpg'),
(5, 'Mojito', 'Minuman segar mojito racikan toko.', 8000, 40, 8, 'seed_mojito.jpg'),
(5, 'Es Sirup', 'Es sirup segar dengan pilihan rasa.', 5000, 40, 8, 'seed_es_sirup.jpg');

INSERT INTO product_options (product_id, type, name, extra_price) VALUES
(11, 'rasa', 'Lemon', 0), (11, 'rasa', 'Strawberry', 1000), (11, 'rasa', 'Blue Ocean', 1000),
(11, 'ukuran', 'Regular', 0), (11, 'ukuran', 'Large', 3000),
(12, 'rasa', 'Cocopandan', 0), (12, 'rasa', 'Melon', 0), (12, 'rasa', 'Mangga', 500),
(12, 'ukuran', 'Regular', 0), (12, 'ukuran', 'Large', 2000);
