-- Jalankan sekali di database kelomart jika tidak ingin import ulang kelomart.sql.
-- Menambah metode pengambilan (ambil di toko / GoSend) dan memasang foto produk bawaan.
USE kelomart;
ALTER TABLE orders
  ADD COLUMN delivery_method ENUM('ambil_di_toko','gosend') NOT NULL DEFAULT 'ambil_di_toko' AFTER note,
  ADD COLUMN delivery_address VARCHAR(255) NULL AFTER delivery_method,
  ADD COLUMN delivery_phone VARCHAR(20) NULL AFTER delivery_address;
UPDATE products SET image_path = 'seed_keripik_singkong.jpg' WHERE name = 'Keripik Singkong 150g' AND image_path IS NULL;
UPDATE products SET image_path = 'seed_biskuit_kelapa.jpg' WHERE name = 'Biskuit Kelapa' AND image_path IS NULL;
UPDATE products SET image_path = 'seed_wafer_cokelat.jpg' WHERE name = 'Wafer Cokelat' AND image_path IS NULL;
UPDATE products SET image_path = 'seed_air_mineral.jpg' WHERE name = 'Air Mineral 600ml' AND image_path IS NULL;
UPDATE products SET image_path = 'seed_teh_botol.jpg' WHERE name = 'Teh Botol 450ml' AND image_path IS NULL;
UPDATE products SET image_path = 'seed_susu_uht.jpg' WHERE name = 'Susu UHT Cokelat 200ml' AND image_path IS NULL;
UPDATE products SET image_path = 'seed_minyak_goreng.jpg' WHERE name = 'Minyak Goreng 1L' AND image_path IS NULL;
UPDATE products SET image_path = 'seed_kecap_manis.jpg' WHERE name = 'Kecap Manis 275ml' AND image_path IS NULL;
UPDATE products SET image_path = 'seed_deterjen_bubuk.jpg' WHERE name = 'Deterjen Bubuk 800g' AND image_path IS NULL;
UPDATE products SET image_path = 'seed_pemutih_pakaian.jpg' WHERE name = 'Pemutih Pakaian 500ml' AND image_path IS NULL;
UPDATE products SET image_path = 'seed_mojito.jpg' WHERE name = 'Mojito' AND image_path IS NULL;
UPDATE products SET image_path = 'seed_es_sirup.jpg' WHERE name = 'Es Sirup' AND image_path IS NULL;
