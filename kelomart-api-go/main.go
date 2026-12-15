package main

import (
	"bufio"
	"fmt"
	"log"
	"net/http"
	"os"
	"strings"

	"github.com/gin-gonic/gin"
)

func env(key, def string) string {
	if v := os.Getenv(key); v != "" {
		return v
	}
	return def
}

func loadDotEnv(path string) {
	f, err := os.Open(path)
	if err != nil {
		return
	}
	defer f.Close()
	sc := bufio.NewScanner(f)
	for sc.Scan() {
		line := strings.TrimSpace(sc.Text())
		if line == "" || strings.HasPrefix(line, "#") {
			continue
		}
		k, v, found := strings.Cut(line, "=")
		if !found {
			continue
		}
		k = strings.TrimSpace(k)
		v = strings.Trim(strings.TrimSpace(v), `"'`)
		if k != "" && os.Getenv(k) == "" {
			_ = os.Setenv(k, v)
		}
	}
}

func main() {
	loadDotEnv(".env")
	openDatabase()

	gin.SetMode(gin.ReleaseMode)
	r := gin.New()
	r.Use(gin.Logger(), recoverJSON(), cors())
	r.MaxMultipartMemory = 8 << 20

	r.Static("/uploads", uploadsDir())
	r.GET("/", func(c *gin.Context) {
		dbKind := "mysql"
		if isPG {
			dbKind = "postgres"
		}
		ok(c, gin.H{"name": "KeloMart API", "version": "2.0", "runtime": "go", "db": dbKind}, "API berjalan")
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
	registerPaymentRoutes(api)
	registerReportRoutes(api)
	registerNotificationRoutes(api)

	addr := ":" + env("PORT", "8000")
	fmt.Printf("KeloMart API (Go) berjalan di http://localhost%s\n", addr)
	log.Fatal(r.Run(addr))
}
