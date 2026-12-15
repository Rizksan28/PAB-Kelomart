package main

import (
	"database/sql"
	"fmt"
	"math"
	"net/http"
	"regexp"
	"time"

	"golang.org/x/crypto/bcrypt"
)

const (
	pinMaxAttempts = 5
	pinLockMinutes = 15
)

var pinRe = regexp.MustCompile(`^\d{6}$`)

func validatePinFormat(pin, field string) {
	if !pinRe.MatchString(pin) {
		validationFail(field, "PIN harus terdiri dari 6 digit angka")
	}
}

// verifyPin memverifikasi PIN transaksi di dalam transaksi tersendiri agar pencatatan gagal/terkunci
// tidak ikut ter-rollback saat transaksi pesanan dibatalkan.
func verifyPin(userID int, pin string) {
	if pin == "" {
		validationFail("pin", "PIN transaksi wajib diisi")
	}
	validatePinFormat(pin, "pin")

	var pinHash sql.NullString
	var failed int
	var lockedUntilStr sql.NullString
	var errMsg string
	var errStatus int

	withTx(func(tx *sql.Tx) {
		err := dbQueryRow(tx,
			"SELECT pin_hash, pin_failed, "+sqlFormatTS("pin_locked_until")+" FROM users WHERE id = ? FOR UPDATE",
			userID,
		).Scan(&pinHash, &failed, &lockedUntilStr)
		must(err)

		if !pinHash.Valid || pinHash.String == "" {
			errStatus = http.StatusPreconditionRequired
			errMsg = "Buat PIN transaksi terlebih dahulu sebelum melanjutkan"
			return
		}

		if lockedUntilStr.Valid && lockedUntilStr.String != "" {
			if lockedAt, err := time.ParseInLocation("2006-01-02 15:04:05", lockedUntilStr.String, time.Local); err == nil {
				if lockedAt.After(time.Now()) {
					mins := int(math.Ceil(time.Until(lockedAt).Minutes()))
					if mins < 1 {
						mins = 1
					}
					errStatus = http.StatusLocked
					errMsg = fmt.Sprintf("PIN terkunci sementara. Coba lagi dalam %d menit.", mins)
					return
				}
			}
		}

		if bcrypt.CompareHashAndPassword([]byte(pinHash.String), []byte(pin)) != nil {
			failed++
			if failed >= pinMaxAttempts {
				_, err = dbExec(tx,
					"UPDATE users SET pin_failed = 0, pin_locked_until = "+sqlNowPlusMinutes("?")+" WHERE id = ?",
					pinLockMinutes, userID,
				)
				must(err)
				errStatus = http.StatusLocked
				errMsg = fmt.Sprintf("PIN salah %d kali. PIN terkunci selama %d menit.", pinMaxAttempts, pinLockMinutes)
				return
			}
			_, err = dbExec(tx, "UPDATE users SET pin_failed = ?, pin_locked_until = NULL WHERE id = ?", failed, userID)
			must(err)
			remaining := pinMaxAttempts - failed
			errStatus = http.StatusUnprocessableEntity
			errMsg = fmt.Sprintf("PIN salah. Sisa %d percobaan sebelum terkunci.", remaining)
			return
		}

		if failed > 0 || lockedUntilStr.Valid {
			_, err = dbExec(tx, "UPDATE users SET pin_failed = 0, pin_locked_until = NULL WHERE id = ?", userID)
			must(err)
		}
	})

	if errStatus != 0 {
		if errStatus == http.StatusUnprocessableEntity {
			fail(errStatus, errMsg, map[string]string{"pin": errMsg})
		}
		fail(errStatus, errMsg)
	}
}

func saveUserPin(userID int, pin string) {
	hash, err := bcrypt.GenerateFromPassword([]byte(pin), bcrypt.DefaultCost)
	must(err)
	_, err = dbExec(db, "UPDATE users SET pin_hash = ?, pin_failed = 0, pin_locked_until = NULL WHERE id = ?", string(hash), userID)
	must(err)
}
