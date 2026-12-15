package main

import (
	"database/sql"
	"net/http"
	"strconv"
	"unicode/utf8"

	"github.com/gin-gonic/gin"
)

type AppNotification struct {
	ID        int    `json:"id"`
	Type      string `json:"type"`
	Title     string `json:"title"`
	Body      string `json:"body"`
	OrderID   *int   `json:"order_id"`
	IsRead    bool   `json:"is_read"`
	CreatedAt string `json:"created_at"`
}

func truncText(s string, max int) string {
	if utf8.RuneCountInString(s) <= max {
		return s
	}
	return string([]rune(s)[:max])
}

func notify(exec dbHandle, userID int, typ, title, body string, orderID *int) {
	_, err := dbExec(exec,
		`INSERT INTO notifications (user_id, type, title, body, order_id) VALUES (?, ?, ?, ?, ?)`,
		userID, typ, truncText(title, 120), truncText(body, 255), orderID,
	)
	must(err)
}

func notifyAdmins(exec dbHandle, typ, title, body string, orderID *int) {
	rows, err := dbQuery(exec, "SELECT id FROM users WHERE role = 'admin'")
	must(err)
	var ids []int
	for rows.Next() {
		var id int
		must(rows.Scan(&id))
		ids = append(ids, id)
	}
	must(rows.Err())
	rows.Close()
	for _, id := range ids {
		notify(exec, id, typ, title, body, orderID)
	}
}

func registerNotificationRoutes(api *gin.RouterGroup) {
	api.GET("/notifications", func(c *gin.Context) {
		user := auth(c, "")
		limit := 50
		if q := c.Query("limit"); q != "" {
			if n, err := strconv.Atoi(q); err == nil && n >= 1 && n <= 100 {
				limit = n
			}
		}

		rows, err := dbQuery(db,
			`SELECT id, type, title, body, order_id, is_read, `+sqlFormatTS("created_at")+`
			 FROM notifications WHERE user_id = ? ORDER BY id DESC LIMIT ?`,
			user.ID, limit,
		)
		must(err)
		defer rows.Close()

		items := []AppNotification{}
		for rows.Next() {
			var n AppNotification
			var oid sql.NullInt64
			must(rows.Scan(&n.ID, &n.Type, &n.Title, &n.Body, &oid, &n.IsRead, &n.CreatedAt))
			if oid.Valid {
				v := int(oid.Int64)
				n.OrderID = &v
			}
			items = append(items, n)
		}
		must(rows.Err())

		var unread int
		must(dbQueryRow(db, "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = false", user.ID).Scan(&unread))

		ok(c, gin.H{"items": items, "unread_count": unread}, "OK")
	})

	api.PUT("/notifications/:id/read", func(c *gin.Context) {
		user := auth(c, "")
		id := pathID(c)
		res, err := dbExec(db, "UPDATE notifications SET is_read = true WHERE id = ? AND user_id = ?", id, user.ID)
		must(err)
		if aff, _ := res.RowsAffected(); aff == 0 {
			var exists int
			if err := dbQueryRow(db, "SELECT id FROM notifications WHERE id = ? AND user_id = ?", id, user.ID).Scan(&exists); err != nil {
				fail(http.StatusNotFound, "Notifikasi tidak ditemukan")
			}
		}
		ok(c, nil, "Notifikasi ditandai dibaca")
	})

	api.PUT("/notifications/read-all", func(c *gin.Context) {
		user := auth(c, "")
		_, err := dbExec(db, "UPDATE notifications SET is_read = true WHERE user_id = ? AND is_read = false", user.ID)
		must(err)
		ok(c, nil, "Semua notifikasi ditandai dibaca")
	})
}
