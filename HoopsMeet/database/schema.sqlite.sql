-- HoopsMeet — schema SQLite (uso locale). © Roberto Di Flumeri
PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS hm_users (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL,
    email TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    level TEXT NOT NULL DEFAULT 'intermedio',
    role TEXT NOT NULL DEFAULT 'qualsiasi',
    bio TEXT NOT NULL DEFAULT '',
    pref_format TEXT NOT NULL DEFAULT 'tutti',
    reliability INTEGER NOT NULL DEFAULT 100,
    games_played INTEGER NOT NULL DEFAULT 0,
    no_shows INTEGER NOT NULL DEFAULT 0,
    last_lat REAL NULL,
    last_lng REAL NULL,
    notify_live INTEGER NOT NULL DEFAULT 1,
    created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS hm_courts (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL,
    address TEXT NOT NULL DEFAULT '',
    lat REAL NOT NULL,
    lng REAL NOT NULL,
    indoor INTEGER NOT NULL DEFAULT 0,
    paid INTEGER NOT NULL DEFAULT 0,
    hoops INTEGER NOT NULL DEFAULT 2,
    photo TEXT NULL,
    created_by INTEGER NOT NULL REFERENCES hm_users(id) ON DELETE CASCADE,
    confirmations INTEGER NOT NULL DEFAULT 0,
    created_at TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_courts_pos ON hm_courts(lat, lng);

CREATE TABLE IF NOT EXISTS hm_court_confirmations (
    court_id INTEGER NOT NULL REFERENCES hm_courts(id) ON DELETE CASCADE,
    user_id INTEGER NOT NULL REFERENCES hm_users(id) ON DELETE CASCADE,
    created_at TEXT NOT NULL,
    PRIMARY KEY (court_id, user_id)
);

CREATE TABLE IF NOT EXISTS hm_events (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    court_id INTEGER NOT NULL REFERENCES hm_courts(id) ON DELETE CASCADE,
    organizer_id INTEGER NOT NULL REFERENCES hm_users(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    kind TEXT NOT NULL DEFAULT 'partita',
    format TEXT NOT NULL DEFAULT '3vs3',
    slots INTEGER NOT NULL,
    level TEXT NOT NULL DEFAULT 'tutti',
    notes TEXT NOT NULL DEFAULT '',
    starts_at TEXT NOT NULL,
    ends_at TEXT NOT NULL,
    series_id INTEGER NULL,
    live INTEGER NOT NULL DEFAULT 0,
    cancelled INTEGER NOT NULL DEFAULT 0,
    created_at TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_events_start ON hm_events(starts_at);

CREATE TABLE IF NOT EXISTS hm_participants (
    event_id INTEGER NOT NULL REFERENCES hm_events(id) ON DELETE CASCADE,
    user_id INTEGER NOT NULL REFERENCES hm_users(id) ON DELETE CASCADE,
    status TEXT NOT NULL,
    attended INTEGER NULL,
    reminded INTEGER NOT NULL DEFAULT 0,
    created_at TEXT NOT NULL,
    PRIMARY KEY (event_id, user_id)
);

CREATE TABLE IF NOT EXISTS hm_notifications (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL REFERENCES hm_users(id) ON DELETE CASCADE,
    kind TEXT NOT NULL,
    title TEXT NOT NULL,
    body TEXT NOT NULL,
    link TEXT NOT NULL DEFAULT '',
    read_at TEXT NULL,
    created_at TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_notif_user ON hm_notifications(user_id, id);

CREATE TABLE IF NOT EXISTS hm_push_subscriptions (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL REFERENCES hm_users(id) ON DELETE CASCADE,
    endpoint TEXT NOT NULL UNIQUE,
    created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS hm_rate_limits (
    k TEXT NOT NULL,
    created_at TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_rate ON hm_rate_limits(k, created_at);
