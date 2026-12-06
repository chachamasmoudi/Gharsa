CREATE TABLE IF NOT EXISTS users (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    full_name     TEXT    NOT NULL,
    email         TEXT    NOT NULL UNIQUE,
    password_hash TEXT    NOT NULL,
    role          TEXT    NOT NULL DEFAULT 'FARMER',
    created_at    TEXT    NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS plots (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id       INTEGER NOT NULL,
    name          TEXT    NOT NULL,
    latitude      REAL,
    longitude     REAL,
    area          REAL,
    crop_type     TEXT,
    soil_type     TEXT,
    planting_date TEXT,
    growth_stage  TEXT,
    created_at    TEXT    NOT NULL DEFAULT (datetime('now')),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS sensors (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    plot_id     INTEGER NOT NULL,
    sensor_type TEXT    NOT NULL,
    unit        TEXT    NOT NULL,
    active      INTEGER NOT NULL DEFAULT 1,
    UNIQUE (plot_id, sensor_type),
    FOREIGN KEY (plot_id) REFERENCES plots(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS sensor_readings (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    sensor_id   INTEGER NOT NULL,
    value       REAL    NOT NULL,
    measured_at TEXT    NOT NULL,
    FOREIGN KEY (sensor_id) REFERENCES sensors(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS alerts (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    plot_id        INTEGER NOT NULL,
    sensor_type    TEXT    NOT NULL,
    level          TEXT    NOT NULL,
    message        TEXT    NOT NULL,
    recommendation TEXT,
    value          REAL    NOT NULL,
    status         TEXT    NOT NULL DEFAULT 'OPEN',
    opened_at      TEXT    NOT NULL,
    closed_at      TEXT,
    updated_at     TEXT,
    FOREIGN KEY (plot_id) REFERENCES plots(id) ON DELETE CASCADE
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_alerts_open
    ON alerts(plot_id, sensor_type) WHERE status = 'OPEN';

CREATE TABLE IF NOT EXISTS sensor_condition_states (
    plot_id          INTEGER NOT NULL,
    sensor_type      TEXT    NOT NULL,
    active_level     TEXT    NOT NULL,
    handled_level    TEXT,
    last_value       REAL    NOT NULL,
    last_measured_at TEXT    NOT NULL,
    PRIMARY KEY (plot_id, sensor_type),
    FOREIGN KEY (plot_id) REFERENCES plots(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS uploaded_images (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    plot_id INTEGER NOT NULL,
    user_id INTEGER NOT NULL,
    file_path TEXT NOT NULL,
    image_type TEXT NOT NULL,
    uploaded_at TEXT NOT NULL DEFAULT (datetime('now')),
    FOREIGN KEY (plot_id) REFERENCES plots(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS disease_analyses (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    image_id INTEGER NOT NULL,
    model_name TEXT NOT NULL,
    predicted_class TEXT NOT NULL,
    confidence REAL NOT NULL,
    analyzed_at TEXT NOT NULL DEFAULT (datetime('now')),
    FOREIGN KEY (image_id) REFERENCES uploaded_images(id) ON DELETE CASCADE
);
