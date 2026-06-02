package com.linkora.dao;

import com.linkora.model.Contact;
import com.linkora.model.Event;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class EventDAO {

    private static final Logger log = LoggerFactory.getLogger(EventDAO.class);

    private final Connection conn;

    public EventDAO() {
        this.conn = DatabaseManager.getInstance().getConnection();
    }

    public int insert(Event event) {
        String sql = """
            INSERT INTO events (title, description, event_date, event_time, location, created_at)
            VALUES (?, ?, ?, ?, ?, ?)
        """;
        try {
            conn.setAutoCommit(false);
            int id;
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, event.getTitle());
                ps.setString(2, event.getDescription());
                ps.setString(3, event.getDate() != null ? event.getDate().toString() : null);
                ps.setString(4, event.getTime() != null ? event.getTime().toString() : null);
                ps.setString(5, event.getLocation());
                ps.setString(6, LocalDateTime.now().toString());
                ps.executeUpdate();
                ResultSet keys = ps.getGeneratedKeys();
                if (!keys.next()) { conn.rollback(); return -1; }
                id = keys.getInt(1);
                event.setId(id);
            }
            syncContacts(id, event.getContacts());
            conn.commit();
            return id;
        } catch (SQLException e) {
            log.error("Ошибка создания события, откат транзакции", e);
            try { conn.rollback(); } catch (SQLException ex) { log.error("Ошибка отката", ex); }
            return -1;
        } finally {
            try { conn.setAutoCommit(true); } catch (SQLException ex) { log.error("Ошибка восстановления autoCommit", ex); }
        }
    }

    public void update(Event event) {
        String sql = "UPDATE events SET title=?, description=?, event_date=?, event_time=?, location=? WHERE id=?";
        try {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, event.getTitle());
                ps.setString(2, event.getDescription());
                ps.setString(3, event.getDate() != null ? event.getDate().toString() : null);
                ps.setString(4, event.getTime() != null ? event.getTime().toString() : null);
                ps.setString(5, event.getLocation());
                ps.setInt(6, event.getId());
                ps.executeUpdate();
            }
            syncContacts(event.getId(), event.getContacts());
            conn.commit();
        } catch (SQLException e) {
            log.error("Ошибка обновления события, откат транзакции", e);
            try { conn.rollback(); } catch (SQLException ex) { log.error("Ошибка отката", ex); }
        } finally {
            try { conn.setAutoCommit(true); } catch (SQLException ex) { log.error("Ошибка восстановления autoCommit", ex); }
        }
    }

    public void delete(int id) {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM events WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Ошибка удаления события", e);
        }
    }

    public List<Event> findAll() {
        List<Event> list = new ArrayList<>();
        String sql = "SELECT * FROM events ORDER BY event_date ASC, event_time ASC";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Event ev = mapRow(rs);
                ev.setContacts(loadContacts(ev.getId()));
                list.add(ev);
            }
        } catch (SQLException e) {
            log.error("Ошибка загрузки событий", e);
        }
        return list;
    }

    public int countUpcoming() {
        String sql = "SELECT COUNT(*) FROM events WHERE event_date >= ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, LocalDate.now().toString());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            log.error("Ошибка подсчёта событий", e);
        }
        return 0;
    }

    private void syncContacts(int eventId, List<Contact> contacts) throws SQLException {
        try (PreparedStatement del = conn.prepareStatement("DELETE FROM event_contacts WHERE event_id=?")) {
            del.setInt(1, eventId);
            del.executeUpdate();
        }
        if (contacts == null || contacts.isEmpty()) return;
        String sql = "INSERT OR IGNORE INTO event_contacts (event_id, contact_id) VALUES (?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Contact c : contacts) {
                ps.setInt(1, eventId);
                ps.setInt(2, c.getId());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private List<Contact> loadContacts(int eventId) {
        List<Contact> contacts = new ArrayList<>();
        String sql = """
            SELECT c.id, c.first_name, c.last_name FROM contacts c
            JOIN event_contacts ec ON ec.contact_id = c.id
            WHERE ec.event_id = ?
            ORDER BY c.first_name, c.last_name
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, eventId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Contact c = new Contact();
                c.setId(rs.getInt("id"));
                c.setFirstName(rs.getString("first_name"));
                c.setLastName(rs.getString("last_name"));
                contacts.add(c);
            }
        } catch (SQLException e) {
            log.error("Ошибка загрузки участников события", e);
        }
        return contacts;
    }

    private Event mapRow(ResultSet rs) throws SQLException {
        Event ev = new Event();
        ev.setId(rs.getInt("id"));
        ev.setTitle(rs.getString("title"));
        ev.setDescription(rs.getString("description"));
        String dateStr = rs.getString("event_date");
        if (dateStr != null) {
            try { ev.setDate(LocalDate.parse(dateStr)); } catch (Exception ignored) {}
        }
        String timeStr = rs.getString("event_time");
        if (timeStr != null && !timeStr.isBlank()) {
            try { ev.setTime(LocalTime.parse(timeStr)); } catch (Exception ignored) {}
        }
        ev.setLocation(rs.getString("location"));
        String createdAt = rs.getString("created_at");
        if (createdAt != null) {
            try { ev.setCreatedAt(LocalDateTime.parse(createdAt)); } catch (Exception ignored) {}
        }
        return ev;
    }
}
