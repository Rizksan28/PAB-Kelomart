package main

import (
	"bytes"
	"io"
	"net/http"
	"os"
	"path/filepath"
	"strings"
	"time"
)

func supabaseStorageEnabled() bool {
	return strings.TrimSpace(os.Getenv("SUPABASE_URL")) != "" &&
		strings.TrimSpace(os.Getenv("SUPABASE_SERVICE_ROLE_KEY")) != ""
}

func supabaseBucket() string {
	return env("SUPABASE_BUCKET", "kelomart-uploads")
}

func publicImageURL(base string, imagePath string) string {
	if imagePath == "" {
		return ""
	}
	if strings.HasPrefix(imagePath, "http://") || strings.HasPrefix(imagePath, "https://") {
		return imagePath
	}
	if supabaseStorageEnabled() {
		supa := strings.TrimRight(strings.TrimSpace(os.Getenv("SUPABASE_URL")), "/")
		return supa + "/storage/v1/object/public/" + supabaseBucket() + "/" + strings.TrimLeft(imagePath, "/")
	}
	return base + "/uploads/" + imagePath
}

func saveUploadFile(filename string, contentType string, data []byte) (string, error) {
	if supabaseStorageEnabled() {
		supa := strings.TrimRight(strings.TrimSpace(os.Getenv("SUPABASE_URL")), "/")
		key := strings.TrimSpace(os.Getenv("SUPABASE_SERVICE_ROLE_KEY"))
		url := supa + "/storage/v1/object/" + supabaseBucket() + "/" + filename

		req, err := http.NewRequest(http.MethodPost, url, bytes.NewReader(data))
		if err != nil {
			return "", err
		}
		req.Header.Set("Authorization", "Bearer "+key)
		req.Header.Set("apikey", key)
		req.Header.Set("Content-Type", contentType)
		req.Header.Set("x-upsert", "true")

		cli := &http.Client{Timeout: 15 * time.Second}
		resp, err := cli.Do(req)
		if err != nil {
			return "", err
		}
		defer resp.Body.Close()
		_, _ = io.ReadAll(resp.Body)
		if resp.StatusCode >= 200 && resp.StatusCode < 300 {
			return publicImageURL("", filename), nil
		}
		return "", err
	}

	dir := uploadsDir()
	if err := os.MkdirAll(dir, 0o775); err != nil {
		return "", err
	}
	if err := os.WriteFile(filepath.Join(dir, filename), data, 0o644); err != nil {
		return "", err
	}
	return filename, nil
}
