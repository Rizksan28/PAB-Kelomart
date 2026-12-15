-- Migrasi KeloMart v3 (MySQL lokal): ganti gosend -> kurir & tambah kolom pembayaran Xendit.
USE kelomart;

UPDATE orders SET delivery_method = 'ambil_di_toko' WHERE delivery_method = 'gosend';
ALTER TABLE orders
  MODIFY COLUMN delivery_method ENUM('ambil_di_toko','kurir') NOT NULL DEFAULT 'ambil_di_toko',
  ADD COLUMN payment_method ENUM('tunai','xendit') NOT NULL DEFAULT 'tunai' AFTER delivery_phone,
  ADD COLUMN payment_status ENUM('belum_bayar','menunggu_pembayaran','lunas','gagal') NOT NULL DEFAULT 'belum_bayar' AFTER payment_method,
  ADD COLUMN payment_type VARCHAR(40) NULL AFTER payment_status,
  ADD COLUMN payment_id VARCHAR(100) NULL AFTER payment_type,
  ADD COLUMN payment_url VARCHAR(255) NULL AFTER payment_id,
  ADD COLUMN paid_at DATETIME NULL AFTER payment_url;

ALTER TABLE notifications
  MODIFY COLUMN type ENUM('order_created','order_status','order_new','order_cancelled','low_stock','payment_paid') NOT NULL;
