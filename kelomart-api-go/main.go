package main

import (
	"database/sql"
	"fmt"
	"log"
	"net/http"
	"os"

	"github.com/gin-gonic/gin"
	"github.com/go-sql-driver/mysql"
)

var db *sql.DB

func env(key, def string) string {
	if v := os.Getenv(key); v != "" {
		return v
	}
	return def
}

func main() {
	cfg := mysql.NewConfig()
	cfg.User = env("DB_USER", "root")
	cfg.Passwd = env("DB_PASS", "")
	cfg.Net = "tcp"
	cfg.Addr = env("DB_HOST", "127.0.0.1") + ":" + env("DB_PORT", "3306")
	cfg.DBName = env("DB_NAME", "kelomart")
	cfg.Params = map[string]string{"charset": "utf8mb4"}
	cfg.Loc = nil
	cfg.ParseTime = false

	var err error
	db, err = sql.Open("mysql", cfg.FormatDSN())
	if err != nil {
		log.Fatal(err)
	}
	db.SetMaxOpenConns(20)
	if err := db.Ping(); err != nil {
		log.Fatalf("Tidak bisa terhubung ke database (%s): %v\nPastikan MySQL di XAMPP menyala dan kelomart.sql sudah diimpor.", cfg.Addr, err)
	}

	gin.SetMode(gin.ReleaseMode)
	r := gin.New()
	r.Use(gin.Logger(), recoverJSON(), cors())
	r.MaxMultipartMemory = 8 << 20

	r.Static("/uploads", uploadsDir())
	r.GET("/", func(c *gin.Context) {
		ok(c, gin.H{"name": "KeloMart API", "version": "1.0", "runtime": "go"}, "API berjalan")
	})
	r.NoRoute(func(c *gin.Context) {
		writeJSON(c, http.StatusNotFound, false, "Endpoint tidak ditemukan", nil)
	})
	r.NoMethod(func(c *gin.Context) {
		writeJSON(c, http.StatusMethodNotAllowed, false, "Metode tidak diizinkan", nil)
	})

	api := r.Group("/api")
	registerAuthRoutes(api)
	registerCatalogRoutes(api)
	registerOrderRoutes(api)
	registerReportRoutes(api)

	addr := ":" + env("PORT", "8000")
	fmt.Printf("KeloMart API (Go) berjalan di http://localhost%s\n", addr)
	log.Fatal(r.Run(addr))
}
