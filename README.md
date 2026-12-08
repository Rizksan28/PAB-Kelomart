# KeloMart

Aplikasi Android untuk toko kelontong: pelanggan melihat katalog dan memesan produk (ambil di toko atau dikirim via GoSend), pemilik toko mengelola produk, stok, pesanan, dan laporan penjualan. Dibuat untuk Tugas Besar Pengembangan Aplikasi Bergerak 2026.

| Bagian | Teknologi |
| --- | --- |
| Android | Kotlin, Jetpack Compose, MVVM, Retrofit, Coil |
| Web service | PHP 8 (tanpa framework), PDO, REST API JSON |
| Database | MySQL / MariaDB |
| Autentikasi | Token Bearer, password di-hash bcrypt |

```
KeloMart/
  kelomart-api/       REST API PHP + database + koleksi Postman
  kelomart-api-go/    REST API versi Go (Gin), kontrak sama dengan versi PHP
  kelomart-android/   Proyek Android Studio
```

## Fitur

**Pelanggan:** registrasi dan login, katalog grid 2 kolom dengan foto produk, pencarian dan filter kategori, tambah cepat ke keranjang, detail produk, pilihan rasa dan ukuran gelas untuk minuman racikan, keranjang, checkout dengan pilihan ambil di toko atau GoSend (alamat dan nomor HP penerima), pelacakan status pesanan, pembatalan pesanan yang masih menunggu.

**Admin / pemilik toko:** dashboard (omzet harian, transaksi, pesanan menunggu, stok menipis, produk terlaris), CRUD produk dengan unggah foto dan varian, CRUD kategori, ketersediaan produk, pengelolaan pesanan lewat alur status, laporan penjualan per periode.

Alur status pesanan: Menunggu Konfirmasi, Diproses, Siap Diambil (atau Siap Dikirim untuk GoSend), Selesai. Ongkir GoSend dibayar pelanggan sesuai tarif aplikasi GoSend dan tidak masuk total pesanan. Pesanan dapat dibatalkan sebelum selesai.

## Menjalankan backend

Prasyarat: PHP 8.1 atau lebih baru (ekstensi pdo_mysql dan fileinfo aktif) dan MySQL. XAMPP sudah mencakup keduanya.

1. Nyalakan MySQL (XAMPP Control Panel).
2. Import database:
   ```
   mysql -u root < kelomart-api/database/kelomart.sql
   ```
   atau lewat phpMyAdmin: Import, pilih file `kelomart.sql`.
3. Jalankan server dari folder `kelomart-api`:
   ```
   php -S 0.0.0.0:8000 -t public public/index.php
   ```
4. Cek `http://localhost:8000/` harus menampilkan `API berjalan`.

Konfigurasi database memakai environment variable (default cocok untuk XAMPP): `DB_HOST=127.0.0.1`, `DB_PORT=3306`, `DB_NAME=kelomart`, `DB_USER=root`, `DB_PASS=` (kosong).

Memakai Apache XAMPP: letakkan folder `kelomart-api` di `htdocs`, arahkan akses ke folder `public` (file `.htaccess` sudah disediakan), lalu sesuaikan `BASE_URL` di Android.

Akun contoh:

| Peran | Email | Password |
| --- | --- | --- |
| Admin | admin@kelomart.test | admin123 |
| Customer | budi@kelomart.test | customer123 |

Ganti kedua password ini sebelum dipakai di luar demo.

## Menjalankan aplikasi Android

1. Buka folder `kelomart-android` di Android Studio (Koala atau lebih baru, JDK 17) dan tunggu Gradle sync.
2. Alamat server diatur di `app/build.gradle.kts` pada `BASE_URL`:
   - Emulator Android: `http://10.0.2.2:8000/` (sudah default)
   - HP fisik: `http://IP-LAPTOP:8000/` (laptop dan HP satu jaringan Wi-Fi, izinkan port 8000 di firewall)
3. Jalankan backend lebih dahulu, lalu Run aplikasi.

## Dokumentasi API

Semua respons memakai bentuk seragam: `{"success": true, "message": "...", "data": ...}`. Endpoint selain register dan login wajib header `Authorization: Bearer <token>`. Koleksi lengkap ada di `kelomart-api/postman/KeloMart.postman_collection.json` (impor ke Postman, jalankan Login dahulu, token tersimpan otomatis).

| Method | Path | Fungsi | Akses |
| --- | --- | --- | --- |
| POST | /api/auth/register | Daftar (selalu customer) | Publik |
| POST | /api/auth/login | Login, mengembalikan token | Publik |
| POST | /api/auth/logout | Cabut token | Login |
| GET | /api/auth/me | Profil pengguna | Login |
| GET | /api/categories | Daftar kategori | Login |
| POST | /api/categories | Tambah kategori | Admin |
| PUT | /api/categories/{id} | Ubah nama kategori | Admin |
| DELETE | /api/categories/{id} | Hapus kategori (jika kosong) | Admin |
| GET | /api/products?search=&category_id=&available= | Daftar produk dengan pencarian | Login |
| GET | /api/products/{id} | Detail produk dan varian | Login |
| GET | /api/products/low-stock | Produk stok menipis | Admin |
| POST | /api/products | Tambah produk | Admin |
| PUT | /api/products/{id} | Ubah produk, ketersediaan, varian | Admin |
| DELETE | /api/products/{id} | Hapus produk | Admin |
| POST | /api/products/{id}/image | Unggah foto (multipart, field `image`) | Admin |
| POST | /api/orders | Buat pesanan | Customer |
| GET | /api/orders?status=&date= | Daftar pesanan (milik sendiri atau semua) | Login |
| GET | /api/orders/{id} | Detail pesanan | Login |
| PUT | /api/orders/{id}/status | Ubah status pesanan | Login (aturan di bawah) |
| GET | /api/reports/dashboard | Ringkasan dashboard | Admin |
| GET | /api/reports/sales?from=&to= | Laporan penjualan per periode | Admin |

Total 21 endpoint (GET, POST, PUT, DELETE), melampaui syarat minimal 12.

## Aturan bisnis penting

- **Stok dikurangi saat pesanan dibuat** (dalam satu database transaction dengan penguncian baris) sehingga dua pelanggan tidak bisa membeli stok terakhir yang sama. Stok dikembalikan otomatis jika pesanan dibatalkan. Stok tidak pernah negatif.
- **Perubahan status:** admin mengikuti alur Menunggu, Diproses, Siap Diambil, Selesai (atau Dibatalkan). Pelanggan hanya boleh membatalkan pesanan miliknya yang masih Menunggu.
- **Harga dihitung server**, bukan dari kiriman aplikasi: harga dasar ditambah harga tambahan varian yang dipilih.
- Produk yang sudah pernah dipesan tidak dihapus permanen, hanya ditandai tidak tersedia, agar riwayat pesanan tetap utuh.
- Omzet dan laporan dihitung dari pesanan berstatus Selesai.
- Keranjang disimpan di aplikasi (memori) sampai checkout.

## Skema database

Tabel: `users`, `api_tokens`, `categories`, `products`, `product_options`, `orders`, `order_items`. Relasi: products ke categories, product_options ke products, orders ke users, order_items ke orders dan products, api_tokens ke users. Skema lengkap ada di `kelomart-api/database/kelomart.sql`.

## Pengujian

- Backend: `bash kelomart-api/tests/smoke.sh` menjalankan skenario login, hak akses, validasi, pesanan beserta varian, stok habis, alur status, pembatalan, laporan, dan unggah gambar. Hasilnya dapat dijadikan bukti pengujian di laporan.
- Android: uji manual per fitur dengan akun contoh di atas (jalankan skenario customer lalu admin).

## Struktur kode Android (MVVM)

```
app/src/main/java/com/kelomart/app/
  data/    Model, ApiService (Retrofit), Repository, SessionStore
  ui/
    common/    Komponen bersama dan state loading, error, kosong
    auth/      Login dan registrasi
    customer/  Katalog, detail, keranjang, pesanan
    admin/     Dashboard, produk, kategori, laporan
```

Setiap layar memiliki ViewModel yang mengekspos StateFlow, dan seluruh akses jaringan lewat satu `Repository`.
