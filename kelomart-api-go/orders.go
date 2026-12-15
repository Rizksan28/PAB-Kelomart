package main

import (
	"database/sql"
	"errors"
	"fmt"
	"net/http"
	"regexp"
	"strconv"
	"strings"
	"time"
	"unicode/utf8"

	"github.com/gin-gonic/gin"
)

var phoneRe = regexp.MustCompile(`^(\+62|62|0)8[0-9]{7,12}$`)

func itoa(n int) string { return strconv.Itoa(n) }

var orderFlow = map[string][]string{
	"menunggu":     {"diproses", "dibatalkan"},
	"diproses":     {"siap_diambil", "dibatalkan"},
	"siap_diambil": {"selesai", "dibatalkan"},
	"selesai":      {},
	"dibatalkan":   {},
}

type OrderItem struct {
	ProductID   int     `json:"product_id"`
	ProductName string  `json:"product_name"`
	OptionsText *string `json:"options_text"`
	Note        *string `json:"note"`
	Quantity    int     `json:"quantity"`
	UnitPrice   int     `json:"unit_price"`
	Subtotal    int     `json:"subtotal"`
}

type Order struct {
	ID              int         `json:"id"`
	OrderCode       *string     `json:"order_code"`
	CustomerName    string      `json:"customer_name"`
	TotalPrice      int         `json:"total_price"`
	Status          string      `json:"status"`
	Note            *string     `json:"note"`
	DeliveryMethod  string      `json:"delivery_method"`
	DeliveryAddress *string     `json:"delivery_address"`
	DeliveryPhone   *string     `json:"delivery_phone"`
	PaymentMethod   string      `json:"payment_method"`
	PaymentStatus   string      `json:"payment_status"`
	PaymentType     *string     `json:"payment_type"`
	PaymentID       *string     `json:"payment_id"`
	PaymentURL      *string     `json:"payment_url"`
	PaidAt          *string     `json:"paid_at"`
	CreatedAt       string      `json:"created_at"`
	UpdatedAt       string      `json:"updated_at"`
	ItemCount       int         `json:"item_count"`
	Items           []OrderItem `json:"items,omitempty"`
	userID          int
}

func orderSelectSQL() string {
	return `SELECT o.id, o.user_id, o.order_code, u.name, o.total_price, o.status, o.note,
		o.delivery_method, o.delivery_address, o.delivery_phone,
		o.payment_method, o.payment_status, o.payment_type, o.payment_id, o.payment_url,
		` + sqlFormatTS("o.paid_at") + `, ` + sqlFormatTS("o.created_at") + `, ` + sqlFormatTS("o.updated_at") + `
		FROM orders o JOIN users u ON u.id = o.user_id`
}

func scanOrder(r rowScanner) (Order, error) {
	var o Order
	var code, note, addr, phone, pType, payID, payURL, paidAt sql.NullString
	err := r.Scan(
		&o.ID, &o.userID, &code, &o.CustomerName, &o.TotalPrice, &o.Status, &note,
		&o.DeliveryMethod, &addr, &phone,
		&o.PaymentMethod, &o.PaymentStatus, &pType, &payID, &payURL, &paidAt,
		&o.CreatedAt, &o.UpdatedAt,
	)
	if addr.Valid {
		o.DeliveryAddress = &addr.String
	}
	if phone.Valid {
		o.DeliveryPhone = &phone.String
	}
	if code.Valid {
		o.OrderCode = &code.String
	}
	if note.Valid {
		o.Note = &note.String
	}
	if pType.Valid && pType.String != "" {
		o.PaymentType = &pType.String
	}
	if payID.Valid && payID.String != "" {
		o.PaymentID = &payID.String
	}
	if payURL.Valid && payURL.String != "" {
		o.PaymentURL = &payURL.String
	}
	if paidAt.Valid && paidAt.String != "" {
		o.PaidAt = &paidAt.String
	}
	return o, err
}

func fillItems(o *Order, withItems bool) {
	rows, err := dbQuery(db, `SELECT product_id, product_name, options_text, note, quantity, unit_price
		FROM order_items WHERE order_id = ? ORDER BY id`, o.ID)
	must(err)
	defer rows.Close()
	items := []OrderItem{}
	for rows.Next() {
		var it OrderItem
		var opt, note sql.NullString
		must(rows.Scan(&it.ProductID, &it.ProductName, &opt, &note, &it.Quantity, &it.UnitPrice))
		if opt.Valid {
			it.OptionsText = &opt.String
		}
		if note.Valid {
			it.Note = &note.String
		}
		it.Subtotal = it.Quantity * it.UnitPrice
		o.ItemCount += it.Quantity
		items = append(items, it)
	}
	must(rows.Err())
	if withItems {
		o.Items = items
	}
}

func loadOrder(id int, user User) Order {
	o, err := scanOrder(dbQueryRow(db, orderSelectSQL()+" WHERE o.id = ?", id))
	if errors.Is(err, sql.ErrNoRows) || (err == nil && user.Role != "admin" && o.userID != user.ID) {
		fail(http.StatusNotFound, "Pesanan tidak ditemukan")
	}
	must(err)
	fillItems(&o, true)
	return o
}

func truncNote(v any) *string {
	s, isStr := v.(string)
	if !isStr {
		return nil
	}
	s = strings.TrimSpace(s)
	if utf8.RuneCountInString(s) > 255 {
		s = string([]rune(s)[:255])
	}
	return &s
}

type orderLine struct {
	pid  int
	name string
	opt  *string
	note *string
	qty  int
	unit int
}

func createOrder(c *gin.Context, user User) {
	in := input(c)
	items, isList := in["items"].([]any)
	if !isList || len(items) == 0 {
		validationFail("items", "Keranjang tidak boleh kosong")
	}

	method := strings.TrimSpace(asString(in["delivery_method"]))
	if method == "" {
		method = "ambil_di_toko"
	} else if method == "gosend" {
		method = "kurir"
	}

	var addr, phone *string
	switch method {
	case "ambil_di_toko":
	case "kurir":
		a := strings.TrimSpace(asString(in["delivery_address"]))
		p := strings.NewReplacer(" ", "", "-", "").Replace(strings.TrimSpace(asString(in["delivery_phone"])))
		errs := map[string]string{}
		if utf8.RuneCountInString(a) < 10 || utf8.RuneCountInString(a) > 255 {
			errs["delivery_address"] = "Alamat pengiriman wajib diisi lengkap (10-255 karakter)"
		}
		if !phoneRe.MatchString(p) {
			errs["delivery_phone"] = "Nomor HP penerima tidak valid"
		}
		if len(errs) > 0 {
			fail(http.StatusUnprocessableEntity, "Validasi gagal", errs)
		}
		addr, phone = &a, &p
	default:
		validationFail("delivery_method", "Metode harus 'ambil_di_toko' atau 'kurir'")
	}

	payMethod := strings.TrimSpace(asString(in["payment_method"]))
	if payMethod == "" {
		payMethod = "tunai"
	} else if payMethod == "midtrans" {
		payMethod = "xendit"
	}
	if payMethod != "tunai" && payMethod != "xendit" {
		validationFail("payment_method", "Metode pembayaran harus 'tunai' atau 'xendit'")
	}
	payStatus := "belum_bayar"
	if payMethod == "xendit" {
		payStatus = "menunggu_pembayaran"
	}

	verifyPin(user.ID, strings.TrimSpace(asString(in["pin"])))

	var orderID int
	var orderCode string
	var total int
	var lines []orderLine

	withTx(func(tx *sql.Tx) {
		total = 0
		lines = []orderLine{}
		lowAlerts := []string{}
		for idx, raw := range items {
			it, _ := raw.(map[string]any)
			key := fmt.Sprintf("items.%d", idx)
			pid, _ := toInt(it["product_id"])
			qty, _ := toInt(it["quantity"])
			if pid < 1 || qty < 1 || qty > 99 {
				validationFail(key, "product_id dan quantity (1-99) wajib valid")
			}

			var name string
			var price, stock, stockMin int
			var available bool
			err := dbQueryRow(tx, "SELECT name, price, stock, stock_min, is_available FROM products WHERE id = ? FOR UPDATE", pid).
				Scan(&name, &price, &stock, &stockMin, &available)
			if errors.Is(err, sql.ErrNoRows) {
				validationFail(key, "Produk tidak ditemukan")
			}
			must(err)
			if !available {
				fail(http.StatusConflict, fmt.Sprintf("Produk '%s' sedang tidak tersedia", name))
			}
			if stock < qty {
				fail(http.StatusConflict, fmt.Sprintf("Stok '%s' tidak cukup (sisa %d)", name, stock))
			}

			unit := price
			var optText []string
			optIDs := []int{}
			seen := map[int]bool{}
			if arr, isArr := it["option_ids"].([]any); isArr {
				for _, x := range arr {
					n, _ := toInt(x)
					if !seen[n] {
						seen[n] = true
						optIDs = append(optIDs, n)
					}
				}
			}
			if len(optIDs) > 0 {
				ph := strings.TrimSuffix(strings.Repeat("?,", len(optIDs)), ",")
				args := []any{pid}
				for _, n := range optIDs {
					args = append(args, n)
				}
				rows, err := dbQuery(tx, "SELECT type, name, extra_price FROM product_options WHERE product_id = ? AND id IN ("+ph+")", args...)
				must(err)
				type opt struct {
					typ, name string
					extra     int
				}
				found := []opt{}
				for rows.Next() {
					var o opt
					must(rows.Scan(&o.typ, &o.name, &o.extra))
					found = append(found, o)
				}
				rows.Close()
				if len(found) != len(optIDs) {
					validationFail(key, "Opsi tidak sesuai dengan produk")
				}
				seenTypes := map[string]bool{}
				for _, o := range found {
					if seenTypes[o.typ] {
						validationFail(key, "Hanya boleh satu pilihan "+o.typ)
					}
					seenTypes[o.typ] = true
					unit += o.extra
					optText = append(optText, o.name)
				}
			}
			l := orderLine{pid: pid, name: name, qty: qty, unit: unit, note: truncNote(it["note"])}
			if len(optText) > 0 {
				s := strings.Join(optText, ", ")
				l.opt = &s
			}
			lines = append(lines, l)
			total += unit * qty
			_, err = dbExec(tx, "UPDATE products SET stock = stock - ? WHERE id = ?", qty, pid)
			must(err)
			if stock-qty <= stockMin {
				lowAlerts = append(lowAlerts, fmt.Sprintf("%s tersisa %d (min %d)", name, stock-qty, stockMin))
			}
		}

		var err error
		orderID, err = dbInsertID(tx, `INSERT INTO orders (user_id, total_price, note, delivery_method, delivery_address, delivery_phone, payment_method, payment_status)
			VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
			user.ID, total, truncNote(in["note"]), method, addr, phone, payMethod, payStatus)
		must(err)

		orderCode = fmt.Sprintf("KM%s%04d", time.Now().Format("060102"), orderID)
		_, err = dbExec(tx, "UPDATE orders SET order_code = ? WHERE id = ?", orderCode, orderID)
		must(err)
		for _, l := range lines {
			_, err = dbExec(tx, `INSERT INTO order_items (order_id, product_id, product_name, options_text, note, quantity, unit_price)
				VALUES (?, ?, ?, ?, ?, ?, ?)`, orderID, l.pid, l.name, l.opt, l.note, l.qty, l.unit)
			must(err)
		}

		notify(tx, user.ID, "order_created", "Pesanan berhasil dibuat",
			fmt.Sprintf("Pesanan %s menunggu konfirmasi toko.", orderCode), &orderID)
		notifyAdmins(tx, "order_new", "Pesanan baru masuk",
			fmt.Sprintf("%s membuat pesanan %s.", user.Name, orderCode), &orderID)
		for _, msg := range lowAlerts {
			notifyAdmins(tx, "low_stock", "Stok produk menipis", msg, nil)
		}
	})

	if payMethod == "xendit" {
		invID, invURL := createXenditInvoice(orderCode, total, lines, user)
		_, err := dbExec(db, "UPDATE orders SET payment_id = ?, payment_url = ? WHERE id = ?", invID, invURL, orderID)
		must(err)
	}

	created(c, loadOrder(orderID, user), "Pesanan berhasil dibuat")
}

func contains(list []string, s string) bool {
	for _, x := range list {
		if x == s {
			return true
		}
	}
	return false
}

func registerOrderRoutes(api *gin.RouterGroup) {
	api.POST("/orders", func(c *gin.Context) {
		createOrder(c, auth(c, "customer"))
	})

	api.GET("/orders", func(c *gin.Context) {
		user := auth(c, "")
		where := []string{}
		args := []any{}
		if user.Role != "admin" {
			where = append(where, "o.user_id = ?")
			args = append(args, user.ID)
		}
		if s := c.Query("status"); s != "" {
			if _, known := orderFlow[s]; known {
				where = append(where, "o.status = ?")
				args = append(args, s)
			}
		}
		if d := c.Query("date"); d != "" && d != "0" {
			where = append(where, sqlDate("o.created_at")+" = ?")
			args = append(args, d)
		}
		w := ""
		if len(where) > 0 {
			w = " WHERE " + strings.Join(where, " AND ")
		}
		rows, err := dbQuery(db, orderSelectSQL()+w+" ORDER BY o.id DESC LIMIT 200", args...)
		must(err)
		orders := []Order{}
		for rows.Next() {
			o, err := scanOrder(rows)
			must(err)
			orders = append(orders, o)
		}
		rows.Close()
		for i := range orders {
			fillItems(&orders[i], false)
		}
		ok(c, orders, "OK")
	})

	api.GET("/orders/:id", func(c *gin.Context) {
		user := auth(c, "")
		ok(c, loadOrder(pathID(c), user), "OK")
	})

	// PUT /api/orders/:id/status   body: {"status": "diproses", "pin"?: "123456"}
	api.PUT("/orders/:id/status", func(c *gin.Context) {
		user := auth(c, "")
		id := pathID(c)
		in := input(c)
		next := asString(in["status"])
		if _, known := orderFlow[next]; !known {
			validationFail("status", "Status tidak dikenal")
		}
		if user.Role == "admin" && next == "dibatalkan" {
			verifyPin(user.ID, strings.TrimSpace(asString(in["pin"])))
		}
		withTx(func(tx *sql.Tx) {
			var owner int
			var status, method, payMethod, payStatus string
			var code sql.NullString
			err := dbQueryRow(tx, "SELECT user_id, status, delivery_method, payment_method, payment_status, order_code FROM orders WHERE id = ? FOR UPDATE", id).
				Scan(&owner, &status, &method, &payMethod, &payStatus, &code)
			if errors.Is(err, sql.ErrNoRows) || (err == nil && user.Role != "admin" && owner != user.ID) {
				fail(http.StatusNotFound, "Pesanan tidak ditemukan")
			}
			must(err)
			if user.Role != "admin" && !(next == "dibatalkan" && status == "menunggu") {
				fail(http.StatusForbidden, "Pelanggan hanya dapat membatalkan pesanan yang masih menunggu konfirmasi")
			}
			if !contains(orderFlow[status], next) {
				fail(http.StatusConflict, fmt.Sprintf("Status tidak dapat diubah dari '%s' ke '%s'", status, next))
			}

			if next == "selesai" && payMethod == "tunai" && payStatus != "lunas" {
				_, err = dbExec(tx, "UPDATE orders SET status = ?, payment_status = 'lunas', paid_at = NOW(), updated_at = NOW() WHERE id = ?", next, id)
			} else {
				_, err = dbExec(tx, "UPDATE orders SET status = ?, updated_at = NOW() WHERE id = ?", next, id)
			}
			must(err)

			if next == "dibatalkan" {
				if isPG {
					_, err = dbExec(tx, `UPDATE products p SET stock = p.stock + i.quantity
						FROM order_items i WHERE i.product_id = p.id AND i.order_id = ?`, id)
				} else {
					_, err = dbExec(tx, `UPDATE products p JOIN order_items i ON i.product_id = p.id
						SET p.stock = p.stock + i.quantity WHERE i.order_id = ?`, id)
				}
				must(err)
			}

			orderLabel := fmt.Sprintf("#%d", id)
			if code.Valid && code.String != "" {
				orderLabel = code.String
			}
			if next == "dibatalkan" {
				if user.Role == "admin" {
					notify(tx, owner, "order_cancelled", "Pesanan dibatalkan",
						fmt.Sprintf("Pesanan %s dibatalkan oleh toko. Stok telah dikembalikan.", orderLabel), &id)
				} else {
					notifyAdmins(tx, "order_cancelled", "Pesanan dibatalkan pelanggan",
						fmt.Sprintf("%s membatalkan pesanan %s.", user.Name, orderLabel), &id)
				}
			} else {
				var title, body string
				switch next {
				case "diproses":
					title = "Pesanan sedang diproses"
					body = fmt.Sprintf("Toko sedang menyiapkan pesanan %s.", orderLabel)
				case "siap_diambil":
					if method == "kurir" || method == "gosend" {
						title = "Pesanan siap dikirim"
						body = fmt.Sprintf("Pesanan %s siap dan akan segera dikirim via kurir.", orderLabel)
					} else {
						title = "Pesanan siap diambil"
						body = fmt.Sprintf("Pesanan %s sudah siap. Silakan ambil di toko.", orderLabel)
					}
				case "selesai":
					title = "Pesanan selesai"
					body = fmt.Sprintf("Terima kasih! Pesanan %s telah selesai.", orderLabel)
				}
				if title != "" {
					notify(tx, owner, "order_status", title, body, &id)
				}
			}
		})
		ok(c, loadOrder(id, user), "Status pesanan diperbarui")
	})
}
