# KeloMart API (Go)

Backend KeloMart versi Go (Gin + MySQL). Kontrak REST API lengkap untuk aplikasi Android KeloMart.

## Persiapan

1. Install Go 1.21 atau lebih baru (https://go.dev/dl/), lalu buka terminal baru dan cek dengan `go version`.
2. Nyalakan MySQL di XAMPP.
3. Import `database/kelomart.sql` lewat phpMyAdmin. Jika database lama sudah ada dan datanya mau dipertahankan, jalankan `database/migrate_v2.sql` (menambah kolom Google Sign-In, profil, PIN transaksi, dan tabel notifikasi).

## Menjalankan

```powershell
cd kelomart-api-go
go mod tidy     # sekali saja, mengunduh dependensi
go run .
```

Server berjalan di `http://localhost:8000`.

## Konfigurasi (opsional, lewat environment variable)

| Variabel | Default |
|---|---|
| DB_HOST | 127.0.0.1 |
| DB_PORT | 3306 |
| DB_NAME | kelomart |
| DB_USER | root |
| DB_PASS | (kosong) |
| PORT | 8000 |
| UPLOAD_DIR | uploads |
| GOOGLE_CLIENT_ID | (kosong, wajib untuk Login Google) |
| DATABASE_URL | (kosong; isi URI PostgreSQL Supabase untuk mode cloud) |
| SUPABASE_URL | (kosong; URL project Supabase untuk Storage) |
| SUPABASE_SERVICE_ROLE_KEY | (kosong; Service Role Key untuk upload ke bucket) |
| XENDIT_SECRET_KEY | (kosong; Secret API Key Xendit Test Mode) |
| XENDIT_CALLBACK_TOKEN | (opsional; Callback verification token Xendit webhook) |

Contoh PowerShell jika MySQL memakai password:

```powershell
$env:DB_PASS="rahasia"; go run .
```

## Akun uji

- Admin: admin@kelomart.test / admin123 (PIN: 123456)
- Pelanggan: budi@kelomart.test / customer123 (PIN: 123456)

## Pengujian

Dengan server menyala, buka terminal lain:

```powershell
powershell -ExecutionPolicy Bypass -File tests/smoke.ps1
```

Koleksi Postman ada di `postman/`.

## Metode pengambilan pesanan

Saat membuat pesanan, kirim `delivery_method`:

- `ambil_di_toko` (default): pelanggan mengambil sendiri di toko.
- `kurir` (alias `gosend` tetap diterima): wajib mengirim `delivery_address` (10 sampai 255 karakter) dan `delivery_phone` (nomor HP Indonesia). Ongkir kurir dibayar terpisah, tidak masuk `total_price`.

## Foto produk

Foto bawaan ada di `uploads/seed_*.jpg` dan sudah terpasang di seed database. Untuk mengganti, pakai upload gambar di menu admin.

## Struktur

- `main.go` koneksi database, router, `.env` loader, file statis `/uploads`
- `helpers.go` respons JSON seragam, validasi, autentikasi token
- `auth.go`, `pin.go`, `notifications.go`, `catalog.go`, `orders.go`, `reports.go` endpoint sesuai domainnya
