-- Migrasi KeloMart v2: mendukung Google Sign-In, profil lengkap, PIN transaksi, dan notifikasi in-app.
-- Jalankan sekali di database kelomart jika tidak ingin import ulang kelomart.sql.
USE kelomart;

ALTER TABLE users
  MODIFY COLUMN password_hash VARCHAR(255) NULL,
  ADD COLUMN google_sub VARCHAR(64) NULL UNIQUE AFTER password_hash,
  ADD COLUMN phone VARCHAR(20) NULL AFTER google_sub,
  ADD COLUMN address VARCHAR(255) NULL AFTER phone,
  ADD COLUMN avatar_path VARCHAR(255) NULL AFTER address,
  ADD COLUMN pin_hash VARCHAR(255) NULL AFTER avatar_path,
  ADD COLUMN pin_failed TINYINT UNSIGNED NOT NULL DEFAULT 0 AFTER pin_hash,
  ADD COLUMN pin_locked_until DATETIME NULL AFTER pin_failed;

CREATE TABLE IF NOT EXISTS notifications (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  user_id INT UNSIGNED NOT NULL,
  type ENUM('order_created','order_status','order_new','order_cancelled','low_stock') NOT NULL,
  title VARCHAR(120) NOT NULL,
  body VARCHAR(255) NOT NULL,
  order_id INT UNSIGNED NULL,
  is_read TINYINT(1) NOT NULL DEFAULT 0,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_notif_user (user_id, is_read, id),
  CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- Pasang profil & PIN contoh (123456) untuk akun seed bila belum diisi.
UPDATE users
SET phone = COALESCE(phone, '081200000001'),
    address = COALESCE(address, 'Jl. Merdeka No. 1, Toko KeloMart'),
    pin_hash = COALESCE(pin_hash, '$2a$10$LOBapH.8vbMT.am9kHt2meqWKH.tp0/ZNjbTW8cucQAahLGIso2by')
WHERE email = 'admin@kelomart.test';

UPDATE users
SET phone = COALESCE(phone, '081234567890'),
    address = COALESCE(address, 'Jl. Melati No. 12, RT 02/03, Kel. Sukamaju'),
    pin_hash = COALESCE(pin_hash, '$2a$10$LOBapH.8vbMT.am9kHt2meqWKH.tp0/ZNjbTW8cucQAahLGIso2by')
WHERE email = 'budi@kelomart.test';
