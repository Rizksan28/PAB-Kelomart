# KeloMart

Aplikasi Android untuk toko kelontong: pelanggan melihat katalog dan memesan produk (ambil di toko atau dikirim via GoSend), pemilik toko mengelola produk, stok, pesanan, dan laporan penjualan. Dibuat untuk Tugas Besar Pengembangan Aplikasi Bergerak 2026.

| Bagian | Teknologi |
| --- | --- |
| Android | Kotlin, Jetpack Compose, MVVM, Retrofit, Coil |
| Web service | Go (Gin), REST API JSON |
| Database | MySQL / MariaDB |
| Autentikasi | Token Bearer, Google Sign-In, PIN 6-digit & password di-hash bcrypt |

```
KeloMart/
  kelomart-api-go/    REST API Go (Gin) + database + skrip uji
  kelomart-android/   Proyek Android Studio
```

## Fitur

**Pelanggan:** onboarding, login email atau Google Sign-In, isi profil & foto, buat/ubah/reset PIN transaksi 6 digit, katalog grid 2 kolom dengan foto produk & produk terlaris, pencarian dan filter kategori, tambah cepat ke keranjang, detail produk, pilihan rasa dan ukuran gelas untuk minuman racikan, keranjang, checkout (Ambil di toko atau Kirim via Kurir dengan prefill alamat/HP profil + konfirmasi PIN), simulasi pembayaran online via **Xendit (Test Mode)** atau tunai, inbox notifikasi status pesanan, pelacakan status pesanan, pembatalan pesanan yang masih menunggu.

**Admin / pemilik toko:** dashboard (omzet harian, grafik 7 hari, transaksi, pesanan menunggu, stok menipis, produk terlaris), notifikasi pesanan baru & stok menipis, CRUD produk dengan unggah foto dan varian, CRUD kategori, ketersediaan produk, pengelolaan pesanan lewat alur status (pembatalan butuh PIN), laporan penjualan per periode.

Alur status pesanan: Menunggu Konfirmasi, Diproses, Siap Diambil (atau Siap Dikirim untuk Kurir), Selesai. Ongkir kurir dibayar terpisah saat barang tiba dan tidak masuk total pesanan. Pesanan dapat dibatalkan sebelum selesai.

## Menjalankan backend

Prasyarat: Go 1.21+ dan MySQL (XAMPP).

1. Nyalakan MySQL (XAMPP Control Panel).
2. Import database:
   ```
   mysql -u root < kelomart-api-go/database/kelomart.sql
   ```
   atau lewat phpMyAdmin: Import, pilih file `kelomart.sql`.
3. Jalankan server dari folder `kelomart-api-go`:
   ```
   go run .
   ```
4. Cek `http://localhost:8000/` harus menampilkan `API berjalan`.

Konfigurasi database memakai environment variable (default cocok untuk XAMPP): `DB_HOST=127.0.0.1`, `DB_PORT=3306`, `DB_NAME=kelomart`, `DB_USER=root`, `DB_PASS=` (kosong), serta `GOOGLE_CLIENT_ID=` untuk Google Sign-In. Bisa juga diletakkan di `kelomart-api-go/.env`.

Akun contoh:

| Peran | Email | Password | PIN |
| --- | --- | --- | --- |
| Admin | admin@kelomart.test | admin123 | 123456 |
| Customer | budi@kelomart.test | customer123 | 123456 |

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
| POST | /api/auth/login | Login email + password | Publik |
| POST | /api/auth/google | Login / daftar via Google ID Token | Publik |
| POST | /api/auth/logout | Cabut token | Login |
| GET | /api/auth/me | Profil pengguna | Login |
| PUT | /api/auth/profile | Ubah nama, no. HP, alamat default | Login |
| POST | /api/auth/avatar | Unggah foto profil (multipart, field `avatar`) | Login |
| PUT | /api/auth/pin | Buat atau ubah PIN 6 digit | Login |
| POST | /api/auth/pin/reset | Reset PIN via password / Google | Login |
| GET | /api/categories | Daftar kategori | Login |
| POST | /api/categories | Tambah kategori | Admin |
| PUT | /api/categories/{id} | Ubah nama kategori | Admin |
| DELETE | /api/categories/{id} | Hapus kategori (jika kosong) | Admin |
| GET | /api/products?search=&category_id=&available= | Daftar produk dengan pencarian | Login |
| GET | /api/products/best-selling?limit= | Produk terlaris | Login |
| GET | /api/products/{id} | Detail produk dan varian | Login |
| GET | /api/products/low-stock | Produk stok menipis | Admin |
| POST | /api/products | Tambah produk | Admin |
| PUT | /api/products/{id} | Ubah produk, ketersediaan, varian | Admin |
| DELETE | /api/products/{id} | Hapus produk | Admin |
| POST | /api/products/{id}/image | Unggah foto (multipart, field `image`) | Admin |
| POST | /api/orders | Buat pesanan (wajib `pin`, mendukung `kurir` & `xendit`) | Customer |
| GET | /api/orders?status=&date= | Daftar pesanan (milik sendiri atau semua) | Login |
| GET | /api/orders/{id} | Detail pesanan | Login |
| PUT | /api/orders/{id}/status | Ubah status pesanan (batal admin wajib `pin`) | Login |
| POST | /api/orders/{id}/payment-sync | Sinkronisasi status invoice Xendit (Test Mode) | Login |
| POST | /api/payments/xendit-webhook | Webhook notifikasi Xendit (`x-callback-token`) | Publik (Xendit) |
| GET | /api/notifications?limit= | Daftar notifikasi & jumlah belum dibaca | Login |
| PUT | /api/notifications/{id}/read | Tandai notifikasi dibaca | Login |
| PUT | /api/notifications/read-all | Tandai semua notifikasi dibaca | Login |
| GET | /api/reports/dashboard | Ringkasan dashboard | Admin |
| GET | /api/reports/sales?from=&to= | Laporan penjualan per periode | Admin |

Total 30 endpoint (GET, POST, PUT, DELETE).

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
