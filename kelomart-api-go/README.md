# KeloMart API (Go)

Backend KeloMart versi Go (Gin + MySQL). Kontrak API sama persis dengan versi PHP di folder `kelomart-api`, jadi aplikasi Android tidak perlu diubah.

## Persiapan

1. Install Go 1.21 atau lebih baru (https://go.dev/dl/), lalu buka terminal baru dan cek dengan `go version`.
2. Nyalakan MySQL di XAMPP.
3. Import `database/kelomart.sql` lewat phpMyAdmin. Jika database lama sudah ada dan datanya mau dipertahankan, cukup jalankan `database/migrate_delivery.sql` (menambah kolom metode pengambilan dan memasang foto produk bawaan).

## Menjalankan

```powershell
cd kelomart-api-go
go mod tidy     # sekali saja, mengunduh dependensi
go run .
```

Server berjalan di `http://localhost:8000`. Hentikan server PHP dulu (Ctrl+C) karena port-nya sama.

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

Contoh PowerShell jika MySQL memakai password:

```powershell
$env:DB_PASS="rahasia"; go run .
```

## Akun uji

- Admin: admin@kelomart.test / admin123
- Pelanggan: budi@kelomart.test / customer123

## Pengujian

Dengan server menyala, buka terminal lain:

```powershell
powershell -ExecutionPolicy Bypass -File tests/smoke.ps1
```

Koleksi Postman ada di `postman/`.

## Metode pengambilan pesanan

Saat membuat pesanan, kirim `delivery_method`:

- `ambil_di_toko` (default): pelanggan mengambil sendiri di toko.
- `gosend`: wajib mengirim `delivery_address` (10 sampai 255 karakter) dan `delivery_phone` (nomor HP Indonesia). Ongkir GoSend dibayar pelanggan sesuai tarif aplikasi GoSend, tidak masuk `total_price`.

## Foto produk

Foto bawaan ada di `uploads/seed_*.jpg` dan sudah terpasang di seed database. Untuk mengganti, pakai upload gambar di menu admin.

## Struktur

- `main.go` koneksi database, router, file statis `/uploads`
- `helpers.go` respons JSON seragam, validasi, autentikasi token
- `auth.go`, `catalog.go`, `orders.go`, `reports.go` endpoint sesuai domainnya
