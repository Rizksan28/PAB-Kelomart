# Uji endpoint KeloMart untuk Windows PowerShell (tanpa WSL/bash).
# Jalankan dari folder kelomart-api-go setelah server menyala:
#   powershell -ExecutionPolicy Bypass -File tests/smoke.ps1
# Catatan: skrip ini mengubah data. Import ulang database/kelomart.sql untuk mereset.
param([string]$Base = "http://localhost:8000")

$script:pass = 0
$script:fail = 0

function Call($Method, $Path, $Body = $null, $Token = $null) {
    $headers = @{}
    if ($Token) { $headers["Authorization"] = "Bearer $Token" }
    $p = @{ Uri = "$Base/api$Path"; Method = $Method; Headers = $headers; ContentType = "application/json"; UseBasicParsing = $true }
    if ($null -ne $Body) { $p.Body = ($Body | ConvertTo-Json -Depth 8) }
    try {
        $r = Invoke-WebRequest @p
        $code = [int]$r.StatusCode
        $txt = $r.Content
    } catch {
        $resp = $_.Exception.Response
        if ($null -eq $resp) { Write-Host "Tidak bisa terhubung ke $Base. Pastikan server Go menyala." -ForegroundColor Red; exit 1 }
        $code = [int]$resp.StatusCode
        if ($_.ErrorDetails -and $_.ErrorDetails.Message) { $txt = $_.ErrorDetails.Message }
        else { $txt = (New-Object IO.StreamReader($resp.GetResponseStream())).ReadToEnd() }
    }
    [pscustomobject]@{ Code = $code; Json = ($txt | ConvertFrom-Json) }
}

function Check($Name, $Cond, $Detail = "") {
    if ($Cond) { $script:pass++; Write-Host "[PASS] $Name" -ForegroundColor Green }
    else { $script:fail++; Write-Host "[FAIL] $Name $Detail" -ForegroundColor Red }
}

# --- Auth & Profil & Google ---
$r = Call POST "/auth/login" @{ email = "admin@kelomart.test"; password = "admin123" }
Check "Login admin" ($r.Code -eq 200 -and $r.Json.data.token -and $r.Json.data.user.has_pin) "(kode $($r.Code))"
$admin = $r.Json.data.token
$r = Call POST "/auth/login" @{ email = "budi@kelomart.test"; password = "customer123" }
Check "Login customer" ($r.Code -eq 200 -and $r.Json.data.token -and $r.Json.data.user.profile_complete)
$cust = $r.Json.data.token
$r = Call POST "/auth/login" @{ email = "x@x.com"; password = "salah" }
Check "Login salah ditolak (401)" ($r.Code -eq 401)
$r = Call POST "/auth/google" @{ id_token = "invalid-token" }
Check "Google token palsu ditolak (401/502/503)" ($r.Code -in 401, 502, 503) "(kode $($r.Code))"
$r = Call GET "/products"
Check "Tanpa token ditolak (401)" ($r.Code -eq 401)
$r = Call POST "/auth/register" @{ name = "Budi"; email = "budi@kelomart.test"; password = "123456" }
Check "Email duplikat ditolak (409)" ($r.Code -eq 409)
$r = Call POST "/auth/register" @{ name = "A"; email = "bukan-email"; password = "1" }
Check "Validasi registrasi (422)" ($r.Code -eq 422)

# Profil & PIN ubah/reset
$r = Call PUT "/auth/profile" @{ name = "Budi Santoso"; phone = "081234567890"; address = "Jl. Melati No. 12, RT 02/03, Kel. Sukamaju" } $cust
Check "Update profil customer" ($r.Code -eq 200 -and $r.Json.data.phone -eq "081234567890")
$r = Call PUT "/auth/profile" @{ name = "B"; phone = "123" } $cust
Check "Validasi profil gagal (422)" ($r.Code -eq 422)
$r = Call PUT "/auth/pin" @{ current_pin = "123456"; pin = "654321" } $cust
Check "Ubah PIN customer" ($r.Code -eq 200 -and $r.Json.data.has_pin)
$r = Call POST "/auth/pin/reset" @{ password = "customer123"; new_pin = "123456" } $cust
Check "Reset PIN dengan password" ($r.Code -eq 200 -and $r.Json.data.has_pin)

# --- Produk ---
$r = Call GET "/products?search=moj" $null $cust
Check "Cari produk 'moj'" ($r.Code -eq 200 -and $r.Json.data.Count -ge 1 -and $r.Json.data[0].options.Count -ge 1)
$r = Call POST "/products" @{ name = "x" } $cust
Check "Customer tidak boleh tambah produk (403)" ($r.Code -eq 403)
$r = Call POST "/products" @{ name = ""; category_id = 99; price = -1 } $admin
Check "Validasi produk (422)" ($r.Code -eq 422)
$r = Call POST "/products" @{ name = "Gula 1kg"; category_id = 3; price = 16000; stock = 2; stock_min = 3 } $admin
Check "Admin tambah produk (201)" ($r.Code -eq 201)
$newId = $r.Json.data.id
$r = Call PUT "/products/$newId" @{ price = 17000; is_available = $true } $admin
Check "Admin ubah produk" ($r.Code -eq 200 -and $r.Json.data.price -eq 17000)

# --- Pesanan + PIN + Notifikasi ---
$orderNoPin = @{ items = @(@{ product_id = 11; quantity = 1; option_ids = @(1, 4) }) }
$r = Call POST "/orders" $orderNoPin $cust
Check "Buat pesanan tanpa PIN ditolak (422)" ($r.Code -eq 422)

$orderWrongPin = @{ items = @(@{ product_id = 11; quantity = 1; option_ids = @(1, 4) }); pin = "999999" }
$r = Call POST "/orders" $orderWrongPin $cust
Check "Buat pesanan PIN salah ditolak (422)" ($r.Code -eq 422)

$order = @{
    items = @(
        @{ product_id = 11; quantity = 2; option_ids = @(1, 5); note = "kurangi es" },
        @{ product_id = 3; quantity = 1; option_ids = @() }
    )
    pin = "123456"
}
$r = Call POST "/orders" $order $cust
Check "Buat pesanan dengan PIN (201)" ($r.Code -eq 201 -and $r.Json.data.status -eq "menunggu")
Check "Harga dihitung server (2 x 11000 + 2500 = 24500)" ($r.Json.data.total_price -eq 24500) "(dapat $($r.Json.data.total_price))"
$oid = $r.Json.data.id

$r = Call GET "/notifications" $null $admin
Check "Admin menerima notifikasi pesanan baru" ($r.Code -eq 200 -and $r.Json.data.unread_count -ge 1)
$r = Call GET "/notifications" $null $cust
Check "Customer menerima notifikasi pesanan dibuat" ($r.Code -eq 200 -and $r.Json.data.unread_count -ge 1)
$nid = $r.Json.data.items[0].id
$r = Call PUT "/notifications/$nid/read" $null $cust
Check "Tandai 1 notifikasi dibaca" ($r.Code -eq 200)
$r = Call PUT "/notifications/read-all" $null $cust
Check "Tandai semua notifikasi dibaca" ($r.Code -eq 200)

$r = Call POST "/orders" @{ items = @(@{ product_id = 3; quantity = 50; option_ids = @() }); pin = "123456" } $cust
Check "Stok tidak cukup ditolak (409)" ($r.Code -eq 409)
$r = Call POST "/orders" @{ items = @(@{ product_id = 11; quantity = 1; option_ids = @(6) }); pin = "123456" } $cust
Check "Opsi tidak sesuai produk ditolak (422)" ($r.Code -eq 422)
$r = Call PUT "/orders/$oid/status" @{ status = "selesai" } $cust
Check "Customer tidak boleh set selesai (403)" ($r.Code -eq 403)
$r = Call PUT "/orders/$oid/status" @{ status = "selesai" } $admin
Check "Lompat status ditolak (409)" ($r.Code -eq 409)
foreach ($s in "diproses", "siap_diambil", "selesai") {
    $r = Call PUT "/orders/$oid/status" @{ status = $s } $admin
    Check "Admin ubah status ke $s" ($r.Code -eq 200 -and $r.Json.data.status -eq $s)
}

$r = Call GET "/products/best-selling" $null $cust
Check "Best selling endpoint untuk customer" ($r.Code -eq 200 -and $r.Json.data.Count -ge 1)

# Pembatalan oleh customer mengembalikan stok
$before = (Call GET "/products/4" $null $cust).Json.data.stock
$r = Call POST "/orders" @{ items = @(@{ product_id = 4; quantity = 3; option_ids = @() }); pin = "123456" } $cust
$o2 = $r.Json.data.id
$mid = (Call GET "/products/4" $null $cust).Json.data.stock
$r = Call PUT "/orders/$o2/status" @{ status = "dibatalkan" } $cust
$after = (Call GET "/products/4" $null $cust).Json.data.stock
Check "Stok berkurang saat pesan ($before ke $mid)" ($mid -eq $before - 3)
Check "Customer batalkan pesanan, stok kembali ($after)" ($r.Code -eq 200 -and $after -eq $before)

# Pembatalan oleh admin wajib PIN (uji pengiriman kurir)
$r = Call POST "/orders" @{
    items = @(@{ product_id = 4; quantity = 1; option_ids = @() })
    delivery_method = "kurir"
    delivery_address = "Jl. Kenanga No. 8, RT 01/02, Kel. Harapan"
    delivery_phone = "081234567890"
    payment_method = "tunai"
    pin = "123456"
} $cust
Check "Buat pesanan kirim via kurir" ($r.Code -eq 201 -and $r.Json.data.delivery_method -eq "kurir")
$o3 = $r.Json.data.id
$r = Call PUT "/orders/$o3/status" @{ status = "dibatalkan" } $admin
Check "Admin batalkan pesanan tanpa PIN ditolak (422)" ($r.Code -eq 422)
$r = Call PUT "/orders/$o3/status" @{ status = "dibatalkan"; pin = "123456" } $admin
Check "Admin batalkan pesanan dengan PIN berhasil" ($r.Code -eq 200 -and $r.Json.data.status -eq "dibatalkan")
$r = Call POST "/payments/xendit-webhook" @{ external_id = "KM000"; status = "PAID" }
Check "Webhook Xendit tanpa callback token ditolak (403 atau 503)" ($r.Code -eq 403 -or $r.Code -eq 503) "(kode $($r.Code))"

# Uji buat invoice Xendit Test Mode + payment-sync
$r = Call POST "/orders" @{
    items = @(@{ product_id = 4; quantity = 1; option_ids = @() })
    delivery_method = "kurir"
    delivery_address = "Jl. Kenanga No. 8, RT 01/02, Kel. Harapan"
    delivery_phone = "081234567890"
    payment_method = "xendit"
    pin = "123456"
} $cust
Check "Buat pesanan + Xendit Invoice (201)" ($r.Code -eq 201 -and $r.Json.data.payment_method -eq "xendit" -and $r.Json.data.payment_url) "(kode $($r.Code))"
if ($r.Code -eq 201) {
    $ox = $r.Json.data.id
    $rs = Call POST "/orders/$ox/payment-sync" $null $cust
    Check "Sync status Xendit Invoice" ($rs.Code -eq 200 -and $rs.Json.data.payment_status -eq "menunggu_pembayaran") "(kode $($rs.Code))"
}

$r = Call GET "/orders" $null $cust
Check "Riwayat pesanan customer" ($r.Code -eq 200 -and $r.Json.data.Count -ge 3)
$r = Call GET "/orders?status=selesai" $null $admin
Check "Admin filter pesanan selesai" ($r.Code -eq 200 -and $r.Json.data.Count -ge 1)

# --- Laporan dan kategori ---
$r = Call GET "/reports/dashboard" $null $admin
Check "Dashboard admin" ($r.Code -eq 200 -and $r.Json.data.today_revenue -ge 24500)
$r = Call GET "/reports/sales" $null $admin
Check "Laporan penjualan" ($r.Code -eq 200 -and $r.Json.data.total_transactions -ge 1)
$r = Call GET "/reports/dashboard" $null $cust
Check "Customer tidak boleh lihat laporan (403)" ($r.Code -eq 403)
$r = Call DELETE "/categories/1" $null $admin
Check "Kategori berisi produk tidak bisa dihapus (409)" ($r.Code -eq 409)
$r = Call DELETE "/products/3" $null $admin
Check "Hapus produk yang pernah dipesan jadi nonaktif" ($r.Code -eq 200)

# --- Logout ---
$r = Call POST "/auth/logout" $null $cust
Check "Logout" ($r.Code -eq 200)
$r = Call GET "/auth/me" $null $cust
Check "Token setelah logout ditolak (401)" ($r.Code -eq 401)

Write-Host ""
Write-Host "Hasil: $script:pass lulus, $script:fail gagal" -ForegroundColor $(if ($script:fail -eq 0) { "Green" } else { "Red" })
if ($script:fail -gt 0) { exit 1 }
