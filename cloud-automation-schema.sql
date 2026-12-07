-- Jalankan pada database Cloudflare D1 yang dipakai sebagai binding DB.
-- Tidak mengubah AUTH_DB yang dipakai untuk autentikasi akun.
CREATE TABLE IF NOT EXISTS timers (
  channel INTEGER PRIMARY KEY CHECK (channel BETWEEN 0 AND 3),
  deadline_at INTEGER NOT NULL,
  updated_at TEXT DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS schedules (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  name TEXT NOT NULL,
  channel INTEGER NOT NULL UNIQUE CHECK (channel BETWEEN 0 AND 3),
  enabled INTEGER NOT NULL DEFAULT 0 CHECK (enabled IN (0, 1)),
  on_time TEXT NOT NULL,
  off_time TEXT NOT NULL,
  weekday_mask INTEGER NOT NULL DEFAULT 127,
  last_on_date TEXT,
  last_off_date TEXT,
  updated_at TEXT DEFAULT CURRENT_TIMESTAMP
);
