package com.linkora.dao;

import com.linkora.model.Reminder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ReminderDAO {

    private static final Logger log = LoggerFactory.getLogger(ReminderDAO.class);

    private final Connection connection;

    public ReminderDAO() {
        this.connection = DatabaseManager.getInstance().getConnection();
    }

    public Reminder insert(Reminder reminder) {
        String sql = """
            INSERT INTO reminders (contact_id, title, description, remind_at, completed, repeat_type)
            VALUES (?, ?, ?, ?, ?, ?)
        """;
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, reminder.getContactId());
            ps.setString(2, reminder.getTitle());
            ps.setString(3, reminder.getDescription());
            ps.setString(4, reminder.getRemindAt().toString());
            ps.setInt(5, reminder.isCompleted() ? 1 : 0);
            ps.setString(6, reminder.getRepeatType());
            ps.executeUpdate();

            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) reminder.setId(keys.getInt(1));
        } catch (SQLException e) {
            log.error("Ошибка добавления напоминания", e);
        }
        return reminder;
    }

    public void update(Reminder reminder) {
        String sql = """
            UPDATE reminders SET
                title = ?, description = ?, remind_at = ?,
                completed = ?, repeat_type = ?
            WHERE id = ?
        """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, reminder.getTitle());
            ps.setString(2, reminder.getDescription());
            ps.setString(3, reminder.getRemindAt().toString());
            ps.setInt(4, reminder.isCompleted() ? 1 : 0);
            ps.setString(5, reminder.getRepeatType());
            ps.setInt(6, reminder.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Ошибка обновления напоминания", e);
        }
    }

    public void markCompleted(int id) {
        String sql = "UPDATE reminders SET completed = 1 WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Ошибка отметки напоминания", e);
        }
    }

    public void delete(int id) {
        String sql = "DELETE FROM reminders WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Ошибка удаления напоминания", e);
        }
    }

    public List<Reminder> findByContactId(int contactId) {
        List<Reminder> list = new ArrayList<>();
        String sql = "SELECT * FROM reminders WHERE contact_id = ? ORDER BY remind_at";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, contactId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            log.error("Ошибка получения напоминаний", e);
        }
        return list;
    }

    public List<Reminder> findAllActive() {
        List<Reminder> list = new ArrayList<>();
        String sql = "SELECT * FROM reminders WHERE completed = 0 ORDER BY remind_at";
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            log.error("Ошибка получения активных напоминаний", e);
        }
        return list;
    }

    public List<Reminder> findOverdue() {
        List<Reminder> list = new ArrayList<>();
        String sql = "SELECT * FROM reminders WHERE completed = 0 AND remind_at < ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, LocalDateTime.now().toString());
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            log.error("Ошибка получения просроченных напоминаний", e);
        }
        return list;
    }

    private Reminder mapRow(ResultSet rs) throws SQLException {
        Reminder r = new Reminder();
        r.setId(rs.getInt("id"));
        r.setContactId(rs.getInt("contact_id"));
        r.setTitle(rs.getString("title"));
        r.setDescription(rs.getString("description"));
        r.setRemindAt(LocalDateTime.parse(rs.getString("remind_at")));
        r.setCompleted(rs.getInt("completed") == 1);
        r.setRepeatType(rs.getString("repeat_type"));
        return r;
    }
}
