# Uji cepat seluruh endpoint. Jalankan setelah server menyala dan database di-import: bash tests/smoke.sh
# Catatan: skrip ini mengubah data (membuat pesanan, produk, dst). Import ulang database/kelomart.sql untuk mereset.
B=${BASE_URL:-http://127.0.0.1:8000}/api
j(){ python3 -c "import sys,json;d=json.load(sys.stdin);print(json.dumps(d,ensure_ascii=False)[:${1:-300}])"; }
tok(){ curl -s -XPOST $B/auth/login -H 'Content-Type: application/json' -d "{\"email\":\"$1\",\"password\":\"$2\"}" | python3 -c "import sys,json;print(json.load(sys.stdin)['data']['token'])"; }
AT=$(tok admin@kelomart.test admin123); CT=$(tok budi@kelomart.test customer123)
H(){ echo "Authorization: Bearer $1"; }
JT='Content-Type: application/json'
echo "--bad login"; curl -s -XPOST $B/auth/login -d '{"email":"x@x.com","password":"zzz"}' -H "$JT" | j
echo "--no token"; curl -s $B/products | j
echo "--register dup"; curl -s -XPOST $B/auth/register -H "$JT" -d '{"name":"Budi","email":"budi@kelomart.test","password":"123456"}' | j
echo "--products search"; curl -s "$B/products?search=moj" -H "$(H $CT)" | j 450
echo "--customer create product (403)"; curl -s -XPOST $B/products -H "$(H $CT)" -H "$JT" -d '{"name":"x"}' | j
echo "--admin create product"; curl -s -XPOST $B/products -H "$(H $AT)" -H "$JT" -d '{"name":"Gula 1kg","category_id":3,"price":16000,"stock":2,"stock_min":3}' | j 200
echo "--validation"; curl -s -XPOST $B/products -H "$(H $AT)" -H "$JT" -d '{"name":"","category_id":99,"price":-1}' | j
echo "--order mojito lemon large x2 + wafer"; curl -s -XPOST $B/orders -H "$(H $CT)" -H "$JT" -d '{"items":[{"product_id":11,"quantity":2,"option_ids":[1,5],"note":"kurangi es"},{"product_id":3,"quantity":1}]}' | j 900
echo "--oversell"; curl -s -XPOST $B/orders -H "$(H $CT)" -H "$JT" -d '{"items":[{"product_id":3,"quantity":5}]}' | j
echo "--bad option"; curl -s -XPOST $B/orders -H "$(H $CT)" -H "$JT" -d '{"items":[{"product_id":11,"quantity":1,"option_ids":[6]}]}' | j
echo "--customer sets selesai (403)"; curl -s -XPUT $B/orders/1/status -H "$(H $CT)" -H "$JT" -d '{"status":"selesai"}' | j
echo "--admin skip to selesai (409)"; curl -s -XPUT $B/orders/1/status -H "$(H $AT)" -H "$JT" -d '{"status":"selesai"}' | j
for s in diproses siap_diambil selesai; do curl -s -XPUT $B/orders/1/status -H "$(H $AT)" -H "$JT" -d "{\"status\":\"$s\"}" | j 120; done
echo "--order2 then customer cancel => stock restored"; curl -s -XPOST $B/orders -H "$(H $CT)" -H "$JT" -d '{"items":[{"product_id":4,"quantity":3}]}' | j 80
curl -s -XPUT $B/orders/2/status -H "$(H $CT)" -H "$JT" -d '{"status":"dibatalkan"}' | j 120
echo "--orders list customer / admin"; curl -s $B/orders -H "$(H $CT)" | j 200; curl -s "$B/orders?status=selesai" -H "$(H $AT)" | j 200
echo "--dashboard"; curl -s $B/reports/dashboard -H "$(H $AT)" | j 600
echo "--sales"; curl -s "$B/reports/sales" -H "$(H $AT)" | j 500
echo "--sales bad date"; curl -s "$B/reports/sales?from=abc" -H "$(H $AT)" | j
echo "--low stock"; curl -s $B/products/low-stock -H "$(H $AT)" | python3 -c "import sys,json;print([p['name'] for p in json.load(sys.stdin)['data']])"
echo "--category delete in use (409)"; curl -s -XDELETE $B/categories/1 -H "$(H $AT)" | j
echo "--delete ordered product => hidden"; curl -s -XDELETE $B/products/3 -H "$(H $AT)" | j
echo "--upload"; printf '\x89PNG\r\n\x1a\n' > /tmp/x.png; python3 - <<'PY'
import zlib,struct
def ch(t,d): c=struct.pack('>I',len(d))+t+d; return c+struct.pack('>I',zlib.crc32(t+d)&0xffffffff)
png=b'\x89PNG\r\n\x1a\n'+ch(b'IHDR',struct.pack('>IIBBBBB',1,1,8,2,0,0,0))+ch(b'IDAT',zlib.compress(b'\x00\xff\x00\x00'))+ch(b'IEND',b'')
open('/tmp/x.png','wb').write(png)
PY
curl -s -XPOST $B/products/1/image -H "$(H $AT)" -F image=@/tmp/x.png | j 400
echo "--logout then reuse"; curl -s -XPOST $B/auth/logout -H "$(H $CT)" | j; curl -s $B/auth/me -H "$(H $CT)" | j
