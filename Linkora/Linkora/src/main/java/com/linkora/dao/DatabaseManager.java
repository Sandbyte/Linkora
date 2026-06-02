package com.linkora.dao;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {

    private static final Logger log = LoggerFactory.getLogger(DatabaseManager.class);

    private static final String DB_NAME = "linkora.db";
    private static final String URL = "jdbc:sqlite:" + DB_NAME;

    private static DatabaseManager instance;
    private Connection connection;

    private DatabaseManager() {
        connect();
        initSchema();
    }

    // Singleton — одно соединение на всё приложение
    public static DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    public Connection getConnection() {
        return connection;
    }

    private void connect() {
        try {
            connection = DriverManager.getConnection(URL);
            try (Statement st = connection.createStatement()) {
                st.execute("PRAGMA foreign_keys = ON");
            }
            log.info("База данных подключена: {}", DB_NAME);
        } catch (SQLException e) {
            log.error("Ошибка подключения к БД", e);
            throw new RuntimeException(e);
        }
    }

    private void initSchema() {
        try (Statement st = connection.createStatement()) {

            // Контакты
            st.execute("""
                CREATE TABLE IF NOT EXISTS contacts (
                    id              INTEGER PRIMARY KEY AUTOINCREMENT,
                    first_name      TEXT NOT NULL,
                    last_name       TEXT,
                    phone           TEXT,
                    email           TEXT,
                    company         TEXT,
                    job_title       TEXT,
                    birthday        TEXT,
                    notes           TEXT,
                    avatar_path     TEXT,
                    last_interaction TEXT,
                    created_at      TEXT NOT NULL
                )
            """);
            // Миграция: добавить job_title если колонки ещё нет (для существующих БД)
            try { st.execute("ALTER TABLE contacts ADD COLUMN job_title TEXT"); }
            catch (SQLException ignored) {}
            try { st.execute("ALTER TABLE contacts ADD COLUMN meet_date TEXT"); } catch (SQLException ignored) {}
            try { st.execute("ALTER TABLE contacts ADD COLUMN phone2 TEXT"); } catch (SQLException ignored) {}
            try { st.execute("ALTER TABLE contacts ADD COLUMN address TEXT"); } catch (SQLException ignored) {}
            try { st.execute("ALTER TABLE contacts ADD COLUMN interests TEXT"); } catch (SQLException ignored) {}

            // Теги
            st.execute("""
                CREATE TABLE IF NOT EXISTS tags (
                    id    INTEGER PRIMARY KEY AUTOINCREMENT,
                    name  TEXT NOT NULL UNIQUE,
                    color TEXT DEFAULT '#888888'
                )
            """);

            // Связь контакт — тег (многие ко многим)
            st.execute("""
                CREATE TABLE IF NOT EXISTS contact_tags (
                    contact_id INTEGER NOT NULL,
                    tag_id     INTEGER NOT NULL,
                    PRIMARY KEY (contact_id, tag_id),
                    FOREIGN KEY (contact_id) REFERENCES contacts(id) ON DELETE CASCADE,
                    FOREIGN KEY (tag_id)     REFERENCES tags(id)     ON DELETE CASCADE
                )
            """);

            // Заметки
            st.execute("""
                CREATE TABLE IF NOT EXISTS notes (
                    id         INTEGER PRIMARY KEY AUTOINCREMENT,
                    contact_id INTEGER NOT NULL,
                    title      TEXT,
                    content    TEXT,
                    created_at TEXT NOT NULL,
                    updated_at TEXT NOT NULL,
                    FOREIGN KEY (contact_id) REFERENCES contacts(id) ON DELETE CASCADE
                )
            """);

            // Напоминания
            st.execute("""
                CREATE TABLE IF NOT EXISTS reminders (
                    id          INTEGER PRIMARY KEY AUTOINCREMENT,
                    contact_id  INTEGER NOT NULL,
                    title       TEXT NOT NULL,
                    description TEXT,
                    remind_at   TEXT NOT NULL,
                    completed   INTEGER DEFAULT 0,
                    repeat_type TEXT DEFAULT 'none',
                    FOREIGN KEY (contact_id) REFERENCES contacts(id) ON DELETE CASCADE
                )
            """);

            // Настройки напоминаний
            st.execute("""
                CREATE TABLE IF NOT EXISTS reminder_settings (
                    id            INTEGER PRIMARY KEY AUTOINCREMENT,
                    type          TEXT NOT NULL UNIQUE,
                    applies_to    TEXT NOT NULL DEFAULT 'all',
                    days_before   TEXT NOT NULL DEFAULT '7',
                    remind_on_day INTEGER NOT NULL DEFAULT 1
                )
            """);

            // События
            st.execute("""
                CREATE TABLE IF NOT EXISTS events (
                    id          INTEGER PRIMARY KEY AUTOINCREMENT,
                    title       TEXT NOT NULL,
                    description TEXT,
                    event_date  TEXT NOT NULL,
                    event_time  TEXT,
                    location    TEXT,
                    created_at  TEXT NOT NULL
                )
            """);

            // Участники события (многие ко многим)
            st.execute("""
                CREATE TABLE IF NOT EXISTS event_contacts (
                    event_id   INTEGER NOT NULL,
                    contact_id INTEGER NOT NULL,
                    PRIMARY KEY (event_id, contact_id),
                    FOREIGN KEY (event_id)   REFERENCES events(id)   ON DELETE CASCADE,
                    FOREIGN KEY (contact_id) REFERENCES contacts(id) ON DELETE CASCADE
                )
            """);

            // Индексы для ускорения поиска (O(log n) вместо O(n))
            st.execute("CREATE INDEX IF NOT EXISTS idx_contacts_name ON contacts (first_name, last_name)");
            st.execute("CREATE INDEX IF NOT EXISTS idx_contacts_birthday ON contacts (birthday)");
            st.execute("CREATE INDEX IF NOT EXISTS idx_reminders_active ON reminders (contact_id, completed, remind_at)");
            st.execute("CREATE INDEX IF NOT EXISTS idx_events_date ON events (event_date ASC)");

            log.info("Схема БД инициализирована.");

        } catch (SQLException e) {
            log.error("Ошибка инициализации схемы", e);
            throw new RuntimeException(e);
        }
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                log.info("Соединение с БД закрыто.");
            }
        } catch (SQLException e) {
            log.error("Ошибка закрытия соединения", e);
        }
    }
}
