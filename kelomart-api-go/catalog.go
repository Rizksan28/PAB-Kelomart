package main

import (
	"crypto/rand"
	"database/sql"
	"encoding/hex"
	"errors"
	"io"
	"net/http"
	"os"
	"path/filepath"
	"strconv"
	"strings"
	"unicode/utf8"

	"github.com/gin-gonic/gin"
)

type Option struct {
	ID         int    `json:"id"`
	Type       string `json:"type"`
	Name       string `json:"name"`
	ExtraPrice int    `json:"extra_price"`
}

type Product struct {
	ID           int      `json:"id"`
	CategoryID   int      `json:"category_id"`
	CategoryName *string  `json:"category_name"`
	Name         string   `json:"name"`
	Description  *string  `json:"description"`
	Price        int      `json:"price"`
	Stock        int      `json:"stock"`
	StockMin     int      `json:"stock_min"`
	IsAvailable  bool     `json:"is_available"`
	IsLowStock   bool     `json:"is_low_stock"`
	ImageURL     *string  `json:"image_url"`
	Options      []Option `json:"options"`
}

const productSelect = `SELECT p.id, p.category_id, c.name, p.name, p.description, p.price, p.stock,
	p.stock_min, p.is_available, p.image_path
	FROM products p JOIN categories c ON c.id = p.category_id`

type rowScanner interface{ Scan(dest ...any) error }

func scanProduct(c *gin.Context, r rowScanner) (Product, error) {
	var p Product
	var imagePath sql.NullString
	var desc sql.NullString
	var cat sql.NullString
	err := r.Scan(&p.ID, &p.CategoryID, &cat, &p.Name, &desc, &p.Price, &p.Stock, &p.StockMin, &p.IsAvailable, &imagePath)
	if err != nil {
		return p, err
	}
	if cat.Valid {
		p.CategoryName = &cat.String
	}
	if desc.Valid {
		p.Description = &desc.String
	}
	p.IsLowStock = p.Stock <= p.StockMin
	if imagePath.Valid && imagePath.String != "" {
		u := publicImageURL(baseURL(c), imagePath.String)
		p.ImageURL = &u
	}
	p.Options = []Option{}
	return p, nil
}

func attachOptions(products []Product) {
	if len(products) == 0 {
		return
	}
	idx := map[int]int{}
	args := make([]any, 0, len(products))
	ph := make([]string, 0, len(products))
	for i, p := range products {
		idx[p.ID] = i
		args = append(args, p.ID)
		ph = append(ph, "?")
	}
	rows, err := dbQuery(db, "SELECT id, product_id, type, name, extra_price FROM product_options WHERE product_id IN ("+
		strings.Join(ph, ",")+") ORDER BY type, id", args...)
	must(err)
	defer rows.Close()
	for rows.Next() {
		var o Option
		var pid int
		must(rows.Scan(&o.ID, &pid, &o.Type, &o.Name, &o.ExtraPrice))
		i := idx[pid]
		products[i].Options = append(products[i].Options, o)
	}
	must(rows.Err())
}

func findProduct(c *gin.Context, id int) Product {
	p, err := scanProduct(c, dbQueryRow(db, productSelect+" WHERE p.id = ?", id))
	if errors.Is(err, sql.ErrNoRows) {
		fail(http.StatusNotFound, "Produk tidak ditemukan")
	}
	must(err)
	ps := []Product{p}
	attachOptions(ps)
	return ps[0]
}

func listProducts(c *gin.Context, where string, args []any, order string, withOptions bool) []Product {
	rows, err := dbQuery(db, productSelect+where+order, args...)
	must(err)
	defer rows.Close()
	out := []Product{}
	for rows.Next() {
		p, err := scanProduct(c, rows)
		must(err)
		out = append(out, p)
	}
	must(rows.Err())
	if withOptions {
		attachOptions(out)
	}
	return out
}

// productFields menampung kolom yang boleh diubah (urutan terjaga).
type productFields struct {
	cols []string
	vals []any
}

func (f *productFields) set(col string, v any) {
	f.cols = append(f.cols, col)
	f.vals = append(f.vals, v)
}

func (f *productFields) has(col string) bool {
	for _, c := range f.cols {
		if c == col {
			return true
		}
	}
	return false
}

func validatedProductFields(in map[string]any, partial bool) *productFields {
	if !partial {
		requireFields(in, "name", "category_id", "price", "stock")
	}
	f := &productFields{}
	if v, present := in["name"]; present && v != nil {
		name := strings.TrimSpace(asString(v))
		if name == "" || utf8.RuneCountInString(name) > 120 {
			validationFail("name", "Nama wajib diisi, maksimal 120 karakter")
		}
		f.set("name", name)
	}
	if v, present := in["category_id"]; present && v != nil {
		cid := intIn(in, "category_id", 1)
		var x int
		err := dbQueryRow(db, "SELECT id FROM categories WHERE id = ?", cid).Scan(&x)
		if errors.Is(err, sql.ErrNoRows) {
			validationFail("category_id", "Kategori tidak ditemukan")
		}
		must(err)
		f.set("category_id", cid)
	}
	if v, present := in["price"]; present && v != nil {
		f.set("price", intIn(in, "price", 0))
	}
	if v, present := in["stock"]; present && v != nil {
		f.set("stock", intIn(in, "stock", 0))
	}
	if v, present := in["stock_min"]; present && v != nil {
		f.set("stock_min", intIn(in, "stock_min", 0))
	}
	if v, present := in["description"]; present {
		if v == nil {
			f.set("description", nil)
		} else {
			f.set("description", strings.TrimSpace(asString(v)))
		}
	}
	if v, present := in["is_available"]; present && v != nil {
		f.set("is_available", toBool(v))
	}
	return f
}

func saveOptions(tx *sql.Tx, productID int, raw any) {
	list, isList := raw.([]any)
	if !isList {
		return
	}
	_, err := dbExec(tx, "DELETE FROM product_options WHERE product_id = ?", productID)
	must(err)
	for _, item := range list {
		o, _ := item.(map[string]any)
		typ := asString(o["type"])
		name := strings.TrimSpace(asString(o["name"]))
		if (typ != "rasa" && typ != "ukuran") || name == "" {
			validationFail("options", "Opsi harus punya type 'rasa'/'ukuran' dan name")
		}
		extra, _ := toInt(o["extra_price"])
		if extra < 0 {
			extra = 0
		}
		_, err := dbExec(tx, "INSERT INTO product_options (product_id, type, name, extra_price) VALUES (?, ?, ?, ?)",
			productID, typ, name, extra)
		must(err)
	}
}

// withTx menjalankan fn di dalam transaksi; panic/fail akan me-rollback.
func withTx(fn func(tx *sql.Tx)) {
	tx, err := db.Begin()
	must(err)
	done := false
	defer func() {
		if !done {
			_ = tx.Rollback()
		}
	}()
	fn(tx)
	must(tx.Commit())
	done = true
}

func uploadsDir() string {
	if d := os.Getenv("UPLOAD_DIR"); d != "" {
		return d
	}
	return "uploads"
}

func registerCatalogRoutes(api *gin.RouterGroup) {
	// ---------- Kategori ----------
	api.GET("/categories", func(c *gin.Context) {
		rows, err := dbQuery(db, `SELECT c.id, c.name, COUNT(p.id) FROM categories c
			LEFT JOIN products p ON p.category_id = c.id GROUP BY c.id, c.name ORDER BY c.id`)
		must(err)
		defer rows.Close()
		type cat struct {
			ID           int    `json:"id"`
			Name         string `json:"name"`
			ProductCount int    `json:"product_count"`
		}
		out := []cat{}
		for rows.Next() {
			var x cat
			must(rows.Scan(&x.ID, &x.Name, &x.ProductCount))
			out = append(out, x)
		}
		must(rows.Err())
		ok(c, out, "OK")
	})

	api.POST("/categories", func(c *gin.Context) {
		auth(c, "admin")
		in := input(c)
		requireFields(in, "name")
		name := strings.TrimSpace(asString(in["name"]))
		id, err := dbInsertID(db, "INSERT INTO categories (name) VALUES (?)", name)
		if isUniqueErr(err) {
			fail(http.StatusConflict, "Nama kategori sudah ada", map[string]string{"name": "Nama kategori sudah ada"})
		}
		must(err)
		created(c, gin.H{"id": id, "name": name}, "Kategori ditambahkan")
	})

	api.PUT("/categories/:id", func(c *gin.Context) {
		auth(c, "admin")
		id := pathID(c)
		in := input(c)
		requireFields(in, "name")
		name := strings.TrimSpace(asString(in["name"]))
		_, err := dbExec(db, "UPDATE categories SET name = ? WHERE id = ?", name, id)
		if isUniqueErr(err) {
			fail(http.StatusConflict, "Nama kategori sudah ada")
		}
		must(err)
		ok(c, gin.H{"id": id, "name": name}, "Kategori diperbarui")
	})

	api.DELETE("/categories/:id", func(c *gin.Context) {
		auth(c, "admin")
		id := pathID(c)
		var n int
		must(dbQueryRow(db, "SELECT COUNT(*) FROM products WHERE category_id = ?", id).Scan(&n))
		if n > 0 {
			fail(http.StatusConflict, "Kategori masih dipakai produk, pindahkan atau hapus produknya dahulu")
		}
		res, err := dbExec(db, "DELETE FROM categories WHERE id = ?", id)
		must(err)
		if aff, _ := res.RowsAffected(); aff == 0 {
			fail(http.StatusNotFound, "Kategori tidak ditemukan")
		}
		ok(c, nil, "Kategori dihapus")
	})

	// ---------- Produk ----------
	api.GET("/products", func(c *gin.Context) {
		where := []string{}
		args := []any{}
		if s := c.Query("search"); s != "" && s != "0" {
			where = append(where, "LOWER(p.name) LIKE LOWER(?)")
			args = append(args, "%"+s+"%")
		}
		if s := c.Query("category_id"); s != "" && s != "0" {
			n, _ := toInt(s)
			where = append(where, "p.category_id = ?")
			args = append(args, n)
		}
		if s := c.Query("available"); s != "" && s != "0" {
			where = append(where, "p.is_available = true AND p.stock > 0")
		}
		w := ""
		if len(where) > 0 {
			w = " WHERE " + strings.Join(where, " AND ")
		}
		ok(c, listProducts(c, w, args, " ORDER BY p.name", true), "OK")
	})

	// Harus sebelum /products/:id. Gin menerima rute statis dan param berdampingan.
	api.GET("/products/low-stock", func(c *gin.Context) {
		auth(c, "admin")
		ok(c, listProducts(c, " WHERE p.stock <= p.stock_min", nil, " ORDER BY p.stock ASC, p.name", false), "OK")
	})

	api.GET("/products/best-selling", func(c *gin.Context) {
		limit := 6
		if q := c.Query("limit"); q != "" {
			if n, err := strconv.Atoi(q); err == nil && n >= 1 && n <= 20 {
				limit = n
			}
		}
		rows, err := dbQuery(db,
			`SELECT p.id, p.category_id, c.name, p.name, p.description, p.price, p.stock,
			        p.stock_min, p.is_available, p.image_path
			 FROM order_items i
			 JOIN orders o ON o.id = i.order_id
			 JOIN products p ON p.id = i.product_id
			 JOIN categories c ON c.id = p.category_id
			 WHERE o.status = 'selesai' AND p.is_available = true AND p.stock > 0
			 GROUP BY p.id, p.category_id, c.name, p.name, p.description, p.price, p.stock, p.stock_min, p.is_available, p.image_path
			 ORDER BY SUM(i.quantity) DESC, SUM(i.quantity * i.unit_price) DESC
			 LIMIT ?`, limit,
		)
		must(err)
		defer rows.Close()
		out := []Product{}
		for rows.Next() {
			p, err := scanProduct(c, rows)
			must(err)
			out = append(out, p)
		}
		must(rows.Err())
		attachOptions(out)
		ok(c, out, "OK")
	})

	api.GET("/products/:id", func(c *gin.Context) {
		ok(c, findProduct(c, pathID(c)), "OK")
	})

	api.POST("/products", func(c *gin.Context) {
		auth(c, "admin")
		in := input(c)
		f := validatedProductFields(in, false)
		if !f.has("description") {
			f.set("description", nil)
		}
		if !f.has("stock_min") {
			f.set("stock_min", 5)
		}
		if !f.has("is_available") {
			f.set("is_available", true)
		}
		var id int
		withTx(func(tx *sql.Tx) {
			q := "INSERT INTO products (" + strings.Join(f.cols, ",") + ") VALUES (" +
				strings.TrimSuffix(strings.Repeat("?,", len(f.cols)), ",") + ")"
			var err error
			id, err = dbInsertID(tx, q, f.vals...)
			must(err)
			saveOptions(tx, id, in["options"])
		})
		created(c, findProduct(c, id), "Produk ditambahkan")
	})

	api.PUT("/products/:id", func(c *gin.Context) {
		auth(c, "admin")
		id := pathID(c)
		findProduct(c, id)
		in := input(c)
		f := validatedProductFields(in, true)
		withTx(func(tx *sql.Tx) {
			if len(f.cols) > 0 {
				sets := make([]string, len(f.cols))
				for i, col := range f.cols {
					sets[i] = col + " = ?"
				}
				_, err := dbExec(tx, "UPDATE products SET "+strings.Join(sets, ", ")+" WHERE id = ?", append(f.vals, id)...)
				must(err)
			}
			saveOptions(tx, id, in["options"])
		})
		ok(c, findProduct(c, id), "Produk diperbarui")
	})

	api.DELETE("/products/:id", func(c *gin.Context) {
		auth(c, "admin")
		id := pathID(c)
		prod := findProduct(c, id)
		_, err := dbExec(db, "DELETE FROM products WHERE id = ?", id)
		if err != nil {
			if isFKRestrictErr(err) {
				// Sudah pernah dipesan: jangan hapus, tandai tidak tersedia.
				_, err2 := dbExec(db, "UPDATE products SET is_available = false WHERE id = ?", id)
				must(err2)
				ok(c, nil, "Produk sudah punya riwayat pesanan, ditandai tidak tersedia")
				return
			}
			must(err)
		}
		if prod.ImageURL != nil && !strings.HasPrefix(*prod.ImageURL, "http") {
			_ = os.Remove(filepath.Join(uploadsDir(), filepath.Base(*prod.ImageURL)))
		}
		ok(c, nil, "Produk dihapus")
	})

	// POST /api/products/:id/image (multipart, field "image")
	api.POST("/products/:id/image", func(c *gin.Context) {
		auth(c, "admin")
		id := pathID(c)
		findProduct(c, id)

		fh, err := c.FormFile("image")
		if err != nil {
			validationFail("image", `File gambar wajib diunggah (field "image")`)
		}
		if fh.Size > maxUploadBytes {
			validationFail("image", "Ukuran gambar maksimal 2 MB")
		}
		f, err := fh.Open()
		must(err)
		defer f.Close()
		data, err := io.ReadAll(io.LimitReader(f, maxUploadBytes+1))
		must(err)
		mime := http.DetectContentType(data)
		ext := map[string]string{"image/jpeg": "jpg", "image/png": "png", "image/webp": "webp"}[mime]
		if ext == "" {
			validationFail("image", "Format harus JPG, PNG, atau WEBP")
		}

		rnd := make([]byte, 4)
		_, _ = rand.Read(rnd)
		name := "product_" + itoa(id) + "_" + hex.EncodeToString(rnd) + "." + ext
		stored, err := saveUploadFile(name, mime, data)
		if err != nil {
			fail(http.StatusInternalServerError, "Gagal menyimpan gambar")
		}

		var old sql.NullString
		_ = dbQueryRow(db, "SELECT image_path FROM products WHERE id = ?", id).Scan(&old)
		_, err = dbExec(db, "UPDATE products SET image_path = ? WHERE id = ?", stored, id)
		must(err)
		if old.Valid && old.String != "" && !strings.HasPrefix(old.String, "http") {
			_ = os.Remove(filepath.Join(uploadsDir(), filepath.Base(old.String)))
		}
		ok(c, findProduct(c, id), "Gambar diunggah")
	})
}
