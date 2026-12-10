-- HoopsMeet — schema MySQL/MariaDB (Aruba). Si può reimportare: non tocca i dati esistenti. © Roberto Di Flumeri
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS hm_users (
    id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(60) NOT NULL,
    email VARCHAR(190) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    level VARCHAR(20) NOT NULL DEFAULT 'intermedio',
    role VARCHAR(20) NOT NULL DEFAULT 'qualsiasi',
    bio VARCHAR(280) NOT NULL DEFAULT '',
    pref_format VARCHAR(10) NOT NULL DEFAULT 'tutti',
    reliability INT NOT NULL DEFAULT 100,
    games_played INT NOT NULL DEFAULT 0,
    no_shows INT NOT NULL DEFAULT 0,
    last_lat DOUBLE NULL,
    last_lng DOUBLE NULL,
    notify_live TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS hm_courts (
    id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(80) NOT NULL,
    address VARCHAR(160) NOT NULL DEFAULT '',
    lat DOUBLE NOT NULL,
    lng DOUBLE NOT NULL,
    indoor TINYINT NOT NULL DEFAULT 0,
    paid TINYINT NOT NULL DEFAULT 0,
    hoops INT NOT NULL DEFAULT 2,
    photo VARCHAR(120) NULL,
    created_by INT UNSIGNED NOT NULL,
    confirmations INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL,
    INDEX idx_courts_pos (lat, lng),
    FOREIGN KEY (created_by) REFERENCES hm_users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS hm_court_confirmations (
    court_id INT UNSIGNED NOT NULL,
    user_id INT UNSIGNED NOT NULL,
    created_at DATETIME NOT NULL,
    PRIMARY KEY (court_id, user_id),
    FOREIGN KEY (court_id) REFERENCES hm_courts(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES hm_users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS hm_events (
    id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    court_id INT UNSIGNED NOT NULL,
    organizer_id INT UNSIGNED NOT NULL,
    title VARCHAR(80) NOT NULL,
    kind VARCHAR(12) NOT NULL DEFAULT 'partita',
    format VARCHAR(10) NOT NULL DEFAULT '3vs3',
    slots INT NOT NULL,
    level VARCHAR(20) NOT NULL DEFAULT 'tutti',
    notes VARCHAR(500) NOT NULL DEFAULT '',
    starts_at DATETIME NOT NULL,
    ends_at DATETIME NOT NULL,
    series_id INT UNSIGNED NULL,
    live TINYINT NOT NULL DEFAULT 0,
    cancelled TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL,
    INDEX idx_events_start (starts_at),
    FOREIGN KEY (court_id) REFERENCES hm_courts(id) ON DELETE CASCADE,
    FOREIGN KEY (organizer_id) REFERENCES hm_users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS hm_participants (
    event_id INT UNSIGNED NOT NULL,
    user_id INT UNSIGNED NOT NULL,
    status VARCHAR(10) NOT NULL,
    attended TINYINT NULL,
    reminded TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL,
    PRIMARY KEY (event_id, user_id),
    FOREIGN KEY (event_id) REFERENCES hm_events(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES hm_users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS hm_notifications (
    id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id INT UNSIGNED NOT NULL,
    kind VARCHAR(20) NOT NULL,
    title VARCHAR(120) NOT NULL,
    body VARCHAR(300) NOT NULL,
    link VARCHAR(120) NOT NULL DEFAULT '',
    read_at DATETIME NULL,
    created_at DATETIME NOT NULL,
    INDEX idx_notif_user (user_id, id),
    FOREIGN KEY (user_id) REFERENCES hm_users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS hm_push_subscriptions (
    id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id INT UNSIGNED NOT NULL,
    endpoint VARCHAR(500) NOT NULL,
    created_at DATETIME NOT NULL,
    UNIQUE KEY uq_endpoint (endpoint(255)),
    FOREIGN KEY (user_id) REFERENCES hm_users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS hm_rate_limits (
    k VARCHAR(120) NOT NULL,
    created_at DATETIME NOT NULL,
    INDEX idx_rate (k, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
