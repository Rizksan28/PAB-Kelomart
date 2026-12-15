package main

import (
	"crypto/rand"
	"crypto/sha256"
	"database/sql"
	"encoding/hex"
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"log"
	"math"
	"net/http"
	"regexp"
	"runtime/debug"
	"strconv"
	"strings"

	"github.com/gin-gonic/gin"
)

const (
	tokenTTLDays   = 7
	maxUploadBytes = 2 * 1024 * 1024
)

// ---------- Respons JSON seragam: {success, message, data} ----------

type envelope struct {
	Success bool   `json:"success"`
	Message string `json:"message"`
	Data    any    `json:"data"`
}

func writeJSON(c *gin.Context, status int, success bool, message string, data any) {
	c.JSON(status, envelope{Success: success, Message: message, Data: data})
}

func ok(c *gin.Context, data any, message string) {
	writeJSON(c, http.StatusOK, true, message, data)
}

func created(c *gin.Context, data any, message string) {
	writeJSON(c, http.StatusCreated, true, message, data)
}

// apiErr dipakai bersama panic agar handler bisa berhenti di tengah jalan
// (mirip exit pada versi PHP). Ditangkap oleh middleware recoverJSON.
type apiErr struct {
	status  int
	message string
	data    any
}

func fail(status int, message string, data ...any) {
	e := &apiErr{status: status, message: message}
	if len(data) > 0 {
		e.data = data[0]
	}
	panic(e)
}

func must(err error) {
	if err != nil {
		panic(err)
	}
}

func recoverJSON() gin.HandlerFunc {
	return func(c *gin.Context) {
		defer func() {
			if rec := recover(); rec != nil {
				if e, isAPI := rec.(*apiErr); isAPI {
					writeJSON(c, e.status, false, e.message, e.data)
				} else {
					log.Printf("panic: %v\n%s", rec, debug.Stack())
					writeJSON(c, http.StatusInternalServerError, false, "Terjadi kesalahan pada server", nil)
				}
				c.Abort()
			}
		}()
		c.Next()
	}
}

func cors() gin.HandlerFunc {
	return func(c *gin.Context) {
		h := c.Writer.Header()
		h.Set("Access-Control-Allow-Origin", "*")
		h.Set("Access-Control-Allow-Headers", "Authorization, Content-Type")
		h.Set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS")
		if c.Request.Method == http.MethodOptions {
			c.AbortWithStatus(http.StatusNoContent)
			return
		}
		c.Next()
	}
}

// ---------- Input ----------

// input membaca body JSON sebagai map (kosong bila bukan JSON valid).
func input(c *gin.Context) map[string]any {
	if v, exists := c.Get("input"); exists {
		return v.(map[string]any)
	}
	in := map[string]any{}
	raw := rawBody(c)
	if len(raw) > 0 {
		_ = json.Unmarshal(raw, &in)
	}
	c.Set("input", in)
	return in
}

func rawBody(c *gin.Context) []byte {
	if v, exists := c.Get("raw"); exists {
		return v.([]byte)
	}
	raw, _ := io.ReadAll(io.LimitReader(c.Request.Body, 1<<20))
	c.Set("raw", raw)
	return raw
}

func requireFields(in map[string]any, fields ...string) {
	errs := map[string]string{}
	for _, f := range fields {
		v, present := in[f]
		if !present || v == nil {
			errs[f] = f + " wajib diisi"
			continue
		}
		if s, isStr := v.(string); isStr && strings.TrimSpace(s) == "" {
			errs[f] = f + " wajib diisi"
		}
	}
	if len(errs) > 0 {
		fail(http.StatusUnprocessableEntity, "Validasi gagal", errs)
	}
}

func toInt(v any) (int, bool) {
	switch t := v.(type) {
	case float64:
		if t != math.Trunc(t) || math.Abs(t) > 1e9 {
			return 0, false
		}
		return int(t), true
	case string:
		n, err := strconv.Atoi(strings.TrimSpace(t))
		return n, err == nil
	}
	return 0, false
}

func intIn(in map[string]any, key string, min int) int {
	n, valid := toInt(in[key])
	if !valid || n < min {
		fail(http.StatusUnprocessableEntity, "Validasi gagal",
			map[string]string{key: fmt.Sprintf("%s harus berupa angka bulat >= %d", key, min)})
	}
	return n
}

func toBool(v any) bool {
	switch t := v.(type) {
	case bool:
		return t
	case float64:
		return t != 0
	case string:
		switch strings.ToLower(strings.TrimSpace(t)) {
		case "1", "true", "yes", "on":
			return true
		}
	}
	return false
}

func validationFail(field, msg string) {
	fail(http.StatusUnprocessableEntity, "Validasi gagal", map[string]string{field: msg})
}

func pathID(c *gin.Context) int {
	n, err := strconv.Atoi(c.Param("id"))
	if err != nil || n < 1 {
		fail(http.StatusNotFound, "Data tidak ditemukan")
	}
	return n
}

func baseURL(c *gin.Context) string {
	scheme := "http"
	if c.Request.TLS != nil || c.GetHeader("X-Forwarded-Proto") == "https" {
		scheme = "https"
	}
	return scheme + "://" + c.Request.Host
}

// ---------- Autentikasi token ----------

type User struct {
	ID              int     `json:"id"`
	Name            string  `json:"name"`
	Email           string  `json:"email"`
	Role            string  `json:"role"`
	Phone           *string `json:"phone"`
	Address         *string `json:"address"`
	AvatarURL       *string `json:"avatar_url"`
	HasPin          bool    `json:"has_pin"`
	HasPassword     bool    `json:"has_password"`
	ProfileComplete bool    `json:"profile_complete"`
}

const userSelect = `SELECT id, name, email, role, phone, address, avatar_path,
	(pin_hash IS NOT NULL AND pin_hash <> '') AS has_pin,
	(password_hash IS NOT NULL AND password_hash <> '') AS has_password
	FROM users`

func scanUser(c *gin.Context, r rowScanner) (User, error) {
	var u User
	var phone, addr, avatar sql.NullString
	err := r.Scan(&u.ID, &u.Name, &u.Email, &u.Role, &phone, &addr, &avatar, &u.HasPin, &u.HasPassword)
	if err != nil {
		return u, err
	}
	if phone.Valid && phone.String != "" {
		u.Phone = &phone.String
	}
	if addr.Valid && addr.String != "" {
		u.Address = &addr.String
	}
	if avatar.Valid && avatar.String != "" {
		url := publicImageURL(baseURL(c), avatar.String)
		u.AvatarURL = &url
	}
	u.ProfileComplete = strings.TrimSpace(u.Name) != "" && u.Phone != nil
	return u, nil
}

func loadUser(c *gin.Context, id int) User {
	u, err := scanUser(c, dbQueryRow(db, userSelect+" WHERE id = ?", id))
	must(err)
	return u
}

var bearerRe = regexp.MustCompile(`(?i)^Bearer\s+(\S+)$`)

func bearerToken(c *gin.Context) string {
	m := bearerRe.FindStringSubmatch(c.GetHeader("Authorization"))
	if m == nil {
		return ""
	}
	return m[1]
}

func hashToken(token string) string {
	sum := sha256.Sum256([]byte(token))
	return hex.EncodeToString(sum[:])
}

func issueToken(userID int) string {
	b := make([]byte, 32)
	_, err := rand.Read(b)
	must(err)
	token := hex.EncodeToString(b)
	_, err = dbExec(db,
		"INSERT INTO api_tokens (user_id, token_hash, expires_at) VALUES (?, ?, "+sqlNowPlusDays("?")+")",
		userID, hashToken(token), tokenTTLDays)
	must(err)
	return token
}

// auth wajib login. role: "admin", "customer", atau "" (keduanya).
func auth(c *gin.Context, role string) User {
	token := bearerToken(c)
	if token == "" {
		fail(http.StatusUnauthorized, "Token tidak ditemukan, silakan login")
	}
	u, err := scanUser(c, dbQueryRow(db,
		`SELECT u.id, u.name, u.email, u.role, u.phone, u.address, u.avatar_path,
		        (u.pin_hash IS NOT NULL AND u.pin_hash <> '') AS has_pin,
		        (u.password_hash IS NOT NULL AND u.password_hash <> '') AS has_password
		 FROM api_tokens t
		 JOIN users u ON u.id = t.user_id
		 WHERE t.token_hash = ? AND t.expires_at > NOW()`, hashToken(token)))
	if errors.Is(err, sql.ErrNoRows) {
		fail(http.StatusUnauthorized, "Token tidak valid atau kedaluwarsa")
	}
	must(err)
	if role != "" && u.Role != role {
		fail(http.StatusForbidden, "Akses ditolak untuk peran Anda")
	}
	return u
}
