package main

import (
	"database/sql"
	"errors"
	"os"
	"strconv"
	"strings"

	"github.com/go-sql-driver/mysql"
	"github.com/jackc/pgx/v5/pgconn"
	_ "github.com/jackc/pgx/v5/stdlib"
)

var (
	db   *sql.DB
	isPG bool
)

type dbHandle interface {
	Exec(query string, args ...any) (sql.Result, error)
	Query(query string, args ...any) (*sql.Rows, error)
	QueryRow(query string, args ...any) *sql.Row
}

func openDatabase() {
	dsn := strings.TrimSpace(os.Getenv("DATABASE_URL"))
	if dsn != "" {
		isPG = true
		var err error
		db, err = sql.Open("pgx", dsn)
		if err != nil {
			panic(err)
		}
		db.SetMaxOpenConns(20)
		if err := db.Ping(); err != nil {
			panic(err)
		}
		return
	}

	isPG = false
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
		panic(err)
	}
	db.SetMaxOpenConns(20)
	if err := db.Ping(); err != nil {
		panic(err)
	}
}

// rebind mengonversi placeholder '?' menjadi '$1, $2, ...' saat memakai PostgreSQL.
func rebind(query string) string {
	if !isPG {
		return query
	}
	var b strings.Builder
	b.Grow(len(query) + 16)
	idx := 1
	inQuote := false
	for i := 0; i < len(query); i++ {
		ch := query[i]
		if ch == '\'' {
			inQuote = !inQuote
			b.WriteByte(ch)
		} else if ch == '?' && !inQuote {
			b.WriteByte('$')
			b.WriteString(strconv.Itoa(idx))
			idx++
		} else {
			b.WriteByte(ch)
		}
	}
	return b.String()
}

func dbExec(h dbHandle, query string, args ...any) (sql.Result, error) {
	return h.Exec(rebind(query), args...)
}

func dbQuery(h dbHandle, query string, args ...any) (*sql.Rows, error) {
	return h.Query(rebind(query), args...)
}

func dbQueryRow(h dbHandle, query string, args ...any) *sql.Row {
	return h.QueryRow(rebind(query), args...)
}

func dbInsertID(h dbHandle, query string, args ...any) (int, error) {
	if isPG {
		var id int
		err := h.QueryRow(rebind(query)+" RETURNING id", args...).Scan(&id)
		return id, err
	}
	res, err := h.Exec(query, args...)
	if err != nil {
		return 0, err
	}
	id, err := res.LastInsertId()
	return int(id), err
}

func isUniqueErr(err error) bool {
	if err == nil {
		return false
	}
	var me *mysql.MySQLError
	if errors.As(err, &me) && me.Number == 1062 {
		return true
	}
	var pe *pgconn.PgError
	return errors.As(err, &pe) && pe.Code == "23505"
}

func isFKRestrictErr(err error) bool {
	if err == nil {
		return false
	}
	var me *mysql.MySQLError
	if errors.As(err, &me) && me.Number == 1451 {
		return true
	}
	var pe *pgconn.PgError
	return errors.As(err, &pe) && pe.Code == "23503"
}

func sqlToday() string {
	if isPG {
		return "CURRENT_DATE"
	}
	return "CURDATE()"
}

func sqlDate(col string) string {
	if isPG {
		return "(" + col + ")::date"
	}
	return "DATE(" + col + ")"
}

func sqlNowPlusDays(param string) string {
	if isPG {
		return "NOW() + (" + param + " * INTERVAL '1 day')"
	}
	return "DATE_ADD(NOW(), INTERVAL " + param + " DAY)"
}

func sqlNowPlusMinutes(param string) string {
	if isPG {
		return "NOW() + (" + param + " * INTERVAL '1 minute')"
	}
	return "DATE_ADD(NOW(), INTERVAL " + param + " MINUTE)"
}

func sqlFormatTS(col string) string {
	if isPG {
		return "TO_CHAR(" + col + ", 'YYYY-MM-DD HH24:MI:SS')"
	}
	return "DATE_FORMAT(" + col + ", '%Y-%m-%d %H:%i:%s')"
}

func sqlLockSuffix() string {
	return " FOR UPDATE"
}
