package main

import (
	"bytes"
	"crypto/subtle"
	"database/sql"
	"encoding/base64"
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"net/http"
	"os"
	"strings"
	"time"

	"github.com/gin-gonic/gin"
)

func xenditSecretKey() string {
	return strings.TrimSpace(os.Getenv("XENDIT_SECRET_KEY"))
}

func xenditCallbackToken() string {
	return strings.TrimSpace(os.Getenv("XENDIT_CALLBACK_TOKEN"))
}

func xenditBasicAuth(secretKey string) string {
	return "Basic " + base64.StdEncoding.EncodeToString([]byte(secretKey+":"))
}

func createXenditInvoice(orderCode string, totalPrice int, items []orderLine, user User) (string, string) {
	secretKey := xenditSecretKey()
	if secretKey == "" {
		fail(http.StatusServiceUnavailable, "XENDIT_SECRET_KEY belum dikonfigurasi di server")
	}

	xenditItems := make([]map[string]any, 0, len(items))
	for _, it := range items {
		xenditItems = append(xenditItems, map[string]any{
			"name":     it.name,
			"quantity": it.qty,
			"price":    it.unit,
		})
	}

	customer := map[string]any{
		"given_names": user.Name,
		"email":       user.Email,
	}
	if user.Phone != nil && *user.Phone != "" {
		customer["mobile_number"] = *user.Phone
	}

	payload := map[string]any{
		"external_id":      orderCode,
		"amount":           totalPrice,
		"payer_email":      user.Email,
		"description":      fmt.Sprintf("Pembayaran pesanan KeloMart %s", orderCode),
		"invoice_duration": 900,
		"currency":         "IDR",
		"items":            xenditItems,
		"customer":         customer,
	}

	raw, _ := json.Marshal(payload)
	req, err := http.NewRequest(http.MethodPost, "https://api.xendit.co/v2/invoices", bytes.NewReader(raw))
	must(err)
	req.Header.Set("Accept", "application/json")
	req.Header.Set("Content-Type", "application/json")
	req.Header.Set("Authorization", xenditBasicAuth(secretKey))

	cli := &http.Client{Timeout: 15 * time.Second}
	resp, err := cli.Do(req)
	if err != nil {
		fail(http.StatusBadGateway, "Gagal menghubungi Xendit API")
	}
	defer resp.Body.Close()

	respBody, _ := io.ReadAll(io.LimitReader(resp.Body, 64*1024))
	var parsed map[string]any
	_ = json.Unmarshal(respBody, &parsed)
	if resp.StatusCode < 200 || resp.StatusCode >= 300 {
		msg := asString(parsed["message"])
		if msg == "" {
			msg = string(respBody)
		}
		fail(http.StatusBadGateway, "Xendit menolak pembuatan invoice: "+msg)
	}

	invID := asString(parsed["id"])
	invURL := asString(parsed["invoice_url"])
	if invID == "" || invURL == "" {
		fail(http.StatusBadGateway, "Respons Xendit Invoice tidak lengkap")
	}
	return invID, invURL
}

func mapXenditStatus(status string) string {
	switch strings.ToUpper(status) {
	case "PAID", "SETTLED":
		return "lunas"
	case "PENDING":
		return "menunggu_pembayaran"
	case "EXPIRED", "FAILED":
		return "gagal"
	default:
		return "menunggu_pembayaran"
	}
}

func applyXenditStatus(orderCode, xStatus, payMethod, payChannel string) {
	mapped := mapXenditStatus(xStatus)
	payType := strings.TrimSpace(payChannel)
	if payType == "" {
		payType = strings.TrimSpace(payMethod)
	}

	withTx(func(tx *sql.Tx) {
		var oid, owner int
		var prevStatus string
		err := dbQueryRow(tx, "SELECT id, user_id, payment_status FROM orders WHERE order_code = ? FOR UPDATE", orderCode).
			Scan(&oid, &owner, &prevStatus)
		if errors.Is(err, sql.ErrNoRows) {
			return
		}
		must(err)

		if prevStatus == "lunas" && mapped != "lunas" {
			return
		}

		if mapped == "lunas" && prevStatus != "lunas" {
			_, err = dbExec(tx, "UPDATE orders SET payment_status = 'lunas', payment_type = ?, paid_at = NOW() WHERE id = ?",
				nilIfEmpty(payType), oid)
			must(err)
			notify(tx, owner, "payment_paid", "Pembayaran berhasil",
				fmt.Sprintf("Pembayaran pesanan %s telah diterima (Xendit).", orderCode), &oid)
			notifyAdmins(tx, "payment_paid", "Pembayaran diterima",
				fmt.Sprintf("Pesanan %s telah lunas via Xendit (%s).", orderCode, strings.ToUpper(payType)), &oid)
		} else {
			_, err = dbExec(tx, "UPDATE orders SET payment_status = ?, payment_type = COALESCE(?, payment_type) WHERE id = ?",
				mapped, nilIfEmpty(payType), oid)
			must(err)
		}
	})
}

func nilIfEmpty(s string) *string {
	s = strings.TrimSpace(s)
	if s == "" {
		return nil
	}
	return &s
}

func registerPaymentRoutes(api *gin.RouterGroup) {
	// Webhook resmi Xendit (verifikasi header x-callback-token)
	api.POST("/payments/xendit-webhook", func(c *gin.Context) {
		expectedToken := xenditCallbackToken()
		if expectedToken == "" {
			fail(http.StatusServiceUnavailable, "XENDIT_CALLBACK_TOKEN belum dikonfigurasi")
		}
		incoming := strings.TrimSpace(c.GetHeader("x-callback-token"))
		if subtle.ConstantTimeCompare([]byte(expectedToken), []byte(incoming)) != 1 {
			fail(http.StatusForbidden, "Callback token Xendit tidak valid")
		}

		in := input(c)
		extID := asString(in["external_id"])
		status := asString(in["status"])
		payMethod := asString(in["payment_method"])
		payChannel := asString(in["payment_channel"])
		if extID == "" {
			validationFail("external_id", "external_id wajib diisi")
		}

		applyXenditStatus(extID, status, payMethod, payChannel)
		ok(c, gin.H{"external_id": extID, "status": status}, "Webhook Xendit diproses")
	})

	// Sinkronisasi status langsung ke Xendit Invoice API
	api.POST("/orders/:id/payment-sync", func(c *gin.Context) {
		user := auth(c, "")
		o := loadOrder(pathID(c), user)
		if o.PaymentMethod != "xendit" {
			ok(c, o, "Pesanan menggunakan metode tunai")
			return
		}
		secretKey := xenditSecretKey()
		if secretKey == "" {
			fail(http.StatusServiceUnavailable, "XENDIT_SECRET_KEY belum dikonfigurasi di server")
		}
		if o.PaymentID == nil || *o.PaymentID == "" {
			fail(http.StatusConflict, "ID invoice Xendit belum tersedia")
		}
		if o.OrderCode == nil || *o.OrderCode == "" {
			fail(http.StatusConflict, "Kode pesanan belum tersedia")
		}

		url := "https://api.xendit.co/v2/invoices/" + *o.PaymentID
		req, err := http.NewRequest(http.MethodGet, url, nil)
		must(err)
		req.Header.Set("Accept", "application/json")
		req.Header.Set("Authorization", xenditBasicAuth(secretKey))

		cli := &http.Client{Timeout: 15 * time.Second}
		resp, err := cli.Do(req)
		if err != nil {
			fail(http.StatusBadGateway, "Gagal mengecek status invoice ke Xendit")
		}
		defer resp.Body.Close()

		raw, _ := io.ReadAll(io.LimitReader(resp.Body, 64*1024))
		var parsed map[string]any
		_ = json.Unmarshal(raw, &parsed)
		if resp.StatusCode < 200 || resp.StatusCode >= 300 {
			fail(http.StatusBadGateway, "Gagal membaca status invoice Xendit")
		}

		xStatus := asString(parsed["status"])
		payMethod := asString(parsed["payment_method"])
		payChannel := asString(parsed["payment_channel"])
		if xStatus != "" {
			applyXenditStatus(*o.OrderCode, xStatus, payMethod, payChannel)
		}
		ok(c, loadOrder(o.ID, user), "Status pembayaran diperbarui")
	})

	// Simulasi pembayaran langsung untuk Xendit Test Mode (hanya aktif dengan key xnd_development_)
	api.POST("/orders/:id/payment-simulate", func(c *gin.Context) {
		user := auth(c, "customer")
		if !strings.HasPrefix(xenditSecretKey(), "xnd_development_") {
			fail(http.StatusForbidden, "Simulasi pembayaran hanya tersedia pada Xendit Test Mode")
		}
		o := loadOrder(pathID(c), user)
		if o.PaymentMethod != "xendit" {
			validationFail("payment_method", "Pesanan ini menggunakan metode pembayaran tunai")
		}
		if o.Status == "dibatalkan" || o.Status == "selesai" {
			fail(http.StatusConflict, "Pesanan sudah tidak dapat dibayar")
		}
		if o.PaymentStatus == "lunas" {
			ok(c, o, "Pesanan sudah lunas")
			return
		}

		in := input(c)
		res := strings.ToLower(strings.TrimSpace(asString(in["result"])))
		channel := strings.TrimSpace(asString(in["payment_channel"]))
		if channel == "" {
			channel = "QRIS"
		}
		if o.OrderCode == nil || *o.OrderCode == "" {
			fail(http.StatusConflict, "Kode pesanan belum tersedia")
		}

		switch res {
		case "success", "paid":
			applyXenditStatus(*o.OrderCode, "PAID", "SIMULATION", channel)
			ok(c, loadOrder(o.ID, user), "Pembayaran simulasi berhasil")
		case "failed", "expired":
			applyXenditStatus(*o.OrderCode, "FAILED", "SIMULATION", channel)
			ok(c, loadOrder(o.ID, user), "Pembayaran simulasi gagal")
		default:
			validationFail("result", "result harus 'success' atau 'failed'")
		}
	})
}
