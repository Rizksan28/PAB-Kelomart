package main

import (
	"database/sql"
	"errors"
	"net/http"
	"net/mail"
	"strings"
	"unicode/utf8"

	"github.com/gin-gonic/gin"
	"golang.org/x/crypto/bcrypt"
)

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
		err := db.QueryRow("SELECT id FROM users WHERE email = ?", email).Scan(&existing)
		if err == nil {
			fail(http.StatusConflict, "Email sudah terdaftar", map[string]string{"email": "Email sudah terdaftar"})
		}
		if !errors.Is(err, sql.ErrNoRows) {
			must(err)
		}

		hash, err := bcrypt.GenerateFromPassword([]byte(password), bcrypt.DefaultCost)
		must(err)
		res, err := db.Exec("INSERT INTO users (name, email, password_hash, role) VALUES (?, ?, ?, 'customer')", name, email, string(hash))
		must(err)
		id, _ := res.LastInsertId()

		created(c, gin.H{
			"token": issueToken(int(id)),
			"user":  User{ID: int(id), Name: name, Email: email, Role: "customer"},
		}, "Registrasi berhasil")
	})

	// POST /api/auth/login
	api.POST("/auth/login", func(c *gin.Context) {
		in := input(c)
		requireFields(in, "email", "password")
		email := strings.ToLower(strings.TrimSpace(asString(in["email"])))

		var u User
		var hash string
		err := db.QueryRow("SELECT id, name, email, role, password_hash FROM users WHERE email = ?", email).
			Scan(&u.ID, &u.Name, &u.Email, &u.Role, &hash)
		if errors.Is(err, sql.ErrNoRows) ||
			(err == nil && bcrypt.CompareHashAndPassword([]byte(hash), []byte(asString(in["password"]))) != nil) {
			fail(http.StatusUnauthorized, "Email atau password salah")
		}
		must(err)
		ok(c, gin.H{"token": issueToken(u.ID), "user": u}, "Login berhasil")
	})

	// POST /api/auth/logout
	api.POST("/auth/logout", func(c *gin.Context) {
		auth(c, "")
		_, err := db.Exec("DELETE FROM api_tokens WHERE token_hash = ?", hashToken(bearerToken(c)))
		must(err)
		ok(c, nil, "Logout berhasil")
	})

	// GET /api/auth/me
	api.GET("/auth/me", func(c *gin.Context) {
		ok(c, auth(c, ""), "OK")
	})
}

func asString(v any) string {
	if s, isStr := v.(string); isStr {
		return s
	}
	return ""
}
