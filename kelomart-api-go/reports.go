package main

import (
	"net/http"
	"time"

	"github.com/gin-gonic/gin"
)

type bestSeller struct {
	ProductID   int    `json:"product_id"`
	ProductName string `json:"product_name"`
	Sold        int    `json:"sold"`
	Revenue     int    `json:"revenue"`
}

func bestSelling(from, to string, limit int) []bestSeller {
	q := `SELECT i.product_id, i.product_name, SUM(i.quantity), SUM(i.quantity * i.unit_price)
		FROM order_items i JOIN orders o ON o.id = i.order_id WHERE o.status = 'selesai'`
	args := []any{}
	if from != "" && to != "" {
		q += " AND " + sqlDate("o.created_at") + " BETWEEN ? AND ?"
		args = append(args, from, to)
	}
	q += " GROUP BY i.product_id, i.product_name ORDER BY SUM(i.quantity) DESC, SUM(i.quantity * i.unit_price) DESC LIMIT ?"
	args = append(args, limit)
	rows, err := dbQuery(db, q, args...)
	must(err)
	defer rows.Close()
	out := []bestSeller{}
	for rows.Next() {
		var b bestSeller
		must(rows.Scan(&b.ProductID, &b.ProductName, &b.Sold, &b.Revenue))
		out = append(out, b)
	}
	must(rows.Err())
	return out
}

func registerReportRoutes(api *gin.RouterGroup) {
	api.GET("/reports/dashboard", func(c *gin.Context) {
		auth(c, "admin")
		var txs, revenue, pending, low, total int
		must(dbQueryRow(db, `SELECT COUNT(*), COALESCE(SUM(total_price), 0) FROM orders
			WHERE status = 'selesai' AND `+sqlDate("created_at")+` = `+sqlToday()).Scan(&txs, &revenue))
		must(dbQueryRow(db, "SELECT COUNT(*) FROM orders WHERE status = 'menunggu'").Scan(&pending))
		must(dbQueryRow(db, "SELECT COUNT(*) FROM products WHERE stock <= stock_min").Scan(&low))
		must(dbQueryRow(db, "SELECT COUNT(*) FROM products").Scan(&total))
		ok(c, gin.H{
			"today_revenue":      revenue,
			"today_transactions": txs,
			"pending_orders":     pending,
			"low_stock_count":    low,
			"total_products":     total,
			"best_selling":       bestSelling("", "", 5),
		}, "OK")
	})

	api.GET("/reports/sales", func(c *gin.Context) {
		auth(c, "admin")
		now := time.Now()
		from := c.DefaultQuery("from", now.AddDate(0, 0, -6).Format("2006-01-02"))
		to := c.DefaultQuery("to", now.Format("2006-01-02"))
		for k, d := range map[string]string{"from": from, "to": to} {
			if t, err := time.Parse("2006-01-02", d); err != nil || t.Format("2006-01-02") != d {
				validationFail(k, "Format tanggal harus YYYY-MM-DD")
			}
		}
		if from > to {
			validationFail("from", "Tanggal awal tidak boleh melebihi tanggal akhir")
		}
		rows, err := dbQuery(db, `SELECT `+sqlDate("created_at")+`, COUNT(*), SUM(total_price) FROM orders
			WHERE status = 'selesai' AND `+sqlDate("created_at")+` BETWEEN ? AND ?
			GROUP BY `+sqlDate("created_at")+` ORDER BY `+sqlDate("created_at"), from, to)
		must(err)
		defer rows.Close()
		type day struct {
			Date         string `json:"date"`
			Transactions int    `json:"transactions"`
			Revenue      int    `json:"revenue"`
		}
		days := []day{}
		totalRev, totalTx := 0, 0
		for rows.Next() {
			var d day
			must(rows.Scan(&d.Date, &d.Transactions, &d.Revenue))
			totalRev += d.Revenue
			totalTx += d.Transactions
			days = append(days, d)
		}
		must(rows.Err())
		c.JSON(http.StatusOK, envelope{true, "OK", gin.H{
			"from": from, "to": to,
			"total_revenue": totalRev, "total_transactions": totalTx,
			"days": days, "best_selling": bestSelling(from, to, 10),
		}})
	})
}
