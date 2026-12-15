package main

import (
	"crypto/rand"
	"database/sql"
	"encoding/hex"
	"encoding/json"
	"errors"
	"io"
	"net/http"
	"net/mail"
	"net/url"
	"os"
	"path/filepath"
	"strconv"
	"strings"
	"time"
	"unicode/utf8"

	"github.com/gin-gonic/gin"
	"golang.org/x/crypto/bcrypt"
)

type googleTokenInfo struct {
	Sub           string
	Email         string
	EmailVerified bool
	Name          string
}

func verifyGoogleIDToken(idToken string) googleTokenInfo {
	clientID := strings.TrimSpace(os.Getenv("GOOGLE_CLIENT_ID"))
	if clientID == "" {
		fail(http.StatusServiceUnavailable, "Login Google belum dikonfigurasi di server")
	}

	cli := &http.Client{Timeout: 10 * time.Second}
	resp, err := cli.Get("https://oauth2.googleapis.com/tokeninfo?id_token=" + url.QueryEscape(idToken))
	if err != nil {
		fail(http.StatusBadGateway, "Gagal menghubungi layanan verifikasi Google")
	}
	defer resp.Body.Close()

	body, _ := io.ReadAll(io.LimitReader(resp.Body, 64*1024))
	if resp.StatusCode != http.StatusOK {
		fail(http.StatusUnauthorized, "Token Google tidak valid atau kedaluwarsa")
	}

	var raw map[string]any
	if err := json.Unmarshal(body, &raw); err != nil {
		fail(http.StatusUnauthorized, "Respons verifikasi Google tidak valid")
	}

	aud := asString(raw["aud"])
	iss := asString(raw["iss"])
	sub := strings.TrimSpace(asString(raw["sub"]))
	email := strings.ToLower(strings.TrimSpace(asString(raw["email"])))
	name := strings.TrimSpace(asString(raw["name"]))
	verified := toBool(raw["email_verified"])
	exp, _ := toInt(raw["exp"])

	if aud != clientID ||
		(iss != "accounts.google.com" && iss != "https://accounts.google.com") ||
		!verified || sub == "" || email == "" ||
		(exp > 0 && int64(exp) <= time.Now().Unix()) {
		fail(http.StatusUnauthorized, "Token Google tidak valid untuk aplikasi ini")
	}
	if name == "" {
		name = strings.Split(email, "@")[0]
	}
	return googleTokenInfo{
		Sub:           sub,
		Email:         email,
		EmailVerified: verified,
		Name:          name,
	}
}

func registerAuthRoutes(api *gin.RouterGroup) {
	// POST /api/auth/register (selalu menjadi customer)
	api.POST("/auth/register", func(c *gin.Context) {
		in := input(c)
		requireFields(in, "name", "email", "password")
		name := strings.TrimSpace(asString(in["name"]))
		email := strings.ToLower(strings.TrimSpace(asString(in["email"])))
		password := asString(in["password"])

		errs := map[string]string{}
		if _, err := mail.ParseAddress(email); err != nil || !strings.Contains(email, ".") {
			errs["email"] = "Format email tidak valid"
		}
		if len(password) < 6 {
			errs["password"] = "Password minimal 6 karakter"
		} else if len(password) > 72 {
			errs["password"] = "Password maksimal 72 karakter"
		}
		if utf8.RuneCountInString(name) < 2 {
			errs["name"] = "Nama minimal 2 karakter"
		}
		if len(errs) > 0 {
			fail(http.StatusUnprocessableEntity, "Validasi gagal", errs)
		}

		var existing int
		err := dbQueryRow(db, "SELECT id FROM users WHERE email = ?", email).Scan(&existing)
		if err == nil {
			fail(http.StatusConflict, "Email sudah terdaftar", map[string]string{"email": "Email sudah terdaftar"})
		}
		if !errors.Is(err, sql.ErrNoRows) {
			must(err)
		}

		hash, err := bcrypt.GenerateFromPassword([]byte(password), bcrypt.DefaultCost)
		must(err)
		id, err := dbInsertID(db, "INSERT INTO users (name, email, password_hash, role) VALUES (?, ?, ?, 'customer')", name, email, string(hash))
		must(err)

		created(c, gin.H{
			"token": issueToken(id),
			"user":  loadUser(c, id),
		}, "Registrasi berhasil")
	})

	// POST /api/auth/login
	api.POST("/auth/login", func(c *gin.Context) {
		in := input(c)
		requireFields(in, "email", "password")
		email := strings.ToLower(strings.TrimSpace(asString(in["email"])))

		var uid int
		var hash sql.NullString
		err := dbQueryRow(db, "SELECT id, password_hash FROM users WHERE email = ?", email).Scan(&uid, &hash)
		if errors.Is(err, sql.ErrNoRows) {
			fail(http.StatusUnauthorized, "Email atau password salah")
		}
		must(err)
		if !hash.Valid || hash.String == "" {
			fail(http.StatusUnauthorized, "Akun ini terdaftar menggunakan Google. Silakan masuk dengan Google.")
		}
		if bcrypt.CompareHashAndPassword([]byte(hash.String), []byte(asString(in["password"]))) != nil {
			fail(http.StatusUnauthorized, "Email atau password salah")
		}
		ok(c, gin.H{"token": issueToken(uid), "user": loadUser(c, uid)}, "Login berhasil")
	})

	// POST /api/auth/google
	api.POST("/auth/google", func(c *gin.Context) {
		in := input(c)
		requireFields(in, "id_token")
		info := verifyGoogleIDToken(strings.TrimSpace(asString(in["id_token"])))

		var uid int
		var subCol sql.NullString
		err := dbQueryRow(db, "SELECT id, google_sub FROM users WHERE google_sub = ? OR email = ? LIMIT 1", info.Sub, info.Email).
			Scan(&uid, &subCol)
		if errors.Is(err, sql.ErrNoRows) {
			name := info.Name
			if utf8.RuneCountInString(name) > 100 {
				name = string([]rune(name)[:100])
			}
			uid, err = dbInsertID(db,
				"INSERT INTO users (name, email, password_hash, google_sub, role) VALUES (?, ?, NULL, ?, 'customer')",
				name, info.Email, info.Sub,
			)
			must(err)
		} else {
			must(err)
			if !subCol.Valid || subCol.String == "" {
				_, err = dbExec(db, "UPDATE users SET google_sub = ? WHERE id = ?", info.Sub, uid)
				must(err)
			}
		}

		ok(c, gin.H{"token": issueToken(uid), "user": loadUser(c, uid)}, "Login Google berhasil")
	})

	// POST /api/auth/logout
	api.POST("/auth/logout", func(c *gin.Context) {
		auth(c, "")
		_, err := dbExec(db, "DELETE FROM api_tokens WHERE token_hash = ?", hashToken(bearerToken(c)))
		must(err)
		ok(c, nil, "Logout berhasil")
	})

	// GET /api/auth/me
	api.GET("/auth/me", func(c *gin.Context) {
		ok(c, auth(c, ""), "OK")
	})

	// PUT /api/auth/profile
	api.PUT("/auth/profile", func(c *gin.Context) {
		user := auth(c, "")
		in := input(c)
		requireFields(in, "name", "phone")
		name := strings.TrimSpace(asString(in["name"]))
		phone := strings.NewReplacer(" ", "", "-", "").Replace(strings.TrimSpace(asString(in["phone"])))
		addr := strings.TrimSpace(asString(in["address"]))

		errs := map[string]string{}
		if utf8.RuneCountInString(name) < 2 || utf8.RuneCountInString(name) > 100 {
			errs["name"] = "Nama harus 2-100 karakter"
		}
		if !phoneRe.MatchString(phone) {
			errs["phone"] = "Nomor HP tidak valid (contoh: 081234567890)"
		}
		var addrPtr *string
		if addr != "" {
			if utf8.RuneCountInString(addr) < 10 || utf8.RuneCountInString(addr) > 255 {
				errs["address"] = "Alamat harus 10-255 karakter"
			} else {
				addrPtr = &addr
			}
		}
		if len(errs) > 0 {
			fail(http.StatusUnprocessableEntity, "Validasi gagal", errs)
		}

		_, err := dbExec(db, "UPDATE users SET name = ?, phone = ?, address = ? WHERE id = ?", name, phone, addrPtr, user.ID)
		must(err)
		ok(c, loadUser(c, user.ID), "Profil berhasil diperbarui")
	})

	// POST /api/auth/avatar (multipart, field "avatar" atau "image")
	api.POST("/auth/avatar", func(c *gin.Context) {
		user := auth(c, "")
		fh, err := c.FormFile("avatar")
		if err != nil {
			fh, err = c.FormFile("image")
		}
		if err != nil {
			validationFail("avatar", `File foto wajib diunggah (field "avatar")`)
		}
		if fh.Size > maxUploadBytes {
			validationFail("avatar", "Ukuran foto maksimal 2 MB")
		}
		f, err := fh.Open()
		must(err)
		defer f.Close()
		data, err := io.ReadAll(io.LimitReader(f, maxUploadBytes+1))
		must(err)
		mime := http.DetectContentType(data)
		ext := map[string]string{"image/jpeg": "jpg", "image/png": "png", "image/webp": "webp"}[mime]
		if ext == "" {
			validationFail("avatar", "Format harus JPG, PNG, atau WEBP")
		}

		rnd := make([]byte, 4)
		_, _ = rand.Read(rnd)
		name := "avatar_" + strconv.Itoa(user.ID) + "_" + hex.EncodeToString(rnd) + "." + ext
		stored, err := saveUploadFile(name, mime, data)
		if err != nil {
			fail(http.StatusInternalServerError, "Gagal menyimpan foto profil")
		}

		var old sql.NullString
		_ = dbQueryRow(db, "SELECT avatar_path FROM users WHERE id = ?", user.ID).Scan(&old)
		_, err = dbExec(db, "UPDATE users SET avatar_path = ? WHERE id = ?", stored, user.ID)
		must(err)
		if old.Valid && old.String != "" && !strings.HasPrefix(old.String, "http") {
			_ = os.Remove(filepath.Join(uploadsDir(), filepath.Base(old.String)))
		}
		ok(c, loadUser(c, user.ID), "Foto profil diperbarui")
	})

	// PUT /api/auth/pin
	api.PUT("/auth/pin", func(c *gin.Context) {
		user := auth(c, "")
		in := input(c)
		requireFields(in, "pin")
		pin := strings.TrimSpace(asString(in["pin"]))
		validatePinFormat(pin, "pin")

		if user.HasPin {
			curr := strings.TrimSpace(asString(in["current_pin"]))
			if curr == "" {
				validationFail("current_pin", "PIN saat ini wajib diisi")
			}
			verifyPin(user.ID, curr)
		}

		saveUserPin(user.ID, pin)
		ok(c, loadUser(c, user.ID), "PIN transaksi berhasil disimpan")
	})

	// POST /api/auth/pin/reset
	api.POST("/auth/pin/reset", func(c *gin.Context) {
		user := auth(c, "")
		in := input(c)
		requireFields(in, "new_pin")
		newPin := strings.TrimSpace(asString(in["new_pin"]))
		validatePinFormat(newPin, "new_pin")

		pwd := asString(in["password"])
		idToken := strings.TrimSpace(asString(in["id_token"]))

		switch {
		case pwd != "":
			var hash sql.NullString
			must(dbQueryRow(db, "SELECT password_hash FROM users WHERE id = ?", user.ID).Scan(&hash))
			if !hash.Valid || hash.String == "" {
				validationFail("password", "Akun ini tidak memiliki password. Verifikasi menggunakan Google.")
			}
			if bcrypt.CompareHashAndPassword([]byte(hash.String), []byte(pwd)) != nil {
				validationFail("password", "Password akun salah")
			}
		case idToken != "":
			info := verifyGoogleIDToken(idToken)
			var sub sql.NullString
			must(dbQueryRow(db, "SELECT google_sub FROM users WHERE id = ?", user.ID).Scan(&sub))
			if info.Email != user.Email && (!sub.Valid || sub.String != info.Sub) {
				fail(http.StatusForbidden, "Akun Google tidak cocok dengan akun yang sedang login")
			}
		default:
			validationFail("password", "Masukkan password akun atau verifikasi ulang dengan Google")
		}

		saveUserPin(user.ID, newPin)
		ok(c, loadUser(c, user.ID), "PIN transaksi berhasil direset")
	})
}

func asString(v any) string {
	if s, isStr := v.(string); isStr {
		return s
	}
	return ""
}
