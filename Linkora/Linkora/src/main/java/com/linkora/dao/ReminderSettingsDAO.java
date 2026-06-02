package com.linkora.dao;

import com.linkora.model.ReminderSettings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ReminderSettingsDAO {

    private static final Logger log = LoggerFactory.getLogger(ReminderSettingsDAO.class);

    private final Connection conn;

    public ReminderSettingsDAO() {
        this.conn = DatabaseManager.getInstance().getConnection();
    }

    public ReminderSettings findByType(String type) {
        String sql = "SELECT * FROM reminder_settings WHERE type = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, type);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRow(rs);
        } catch (SQLException e) {
            log.error("Ошибка загрузки настроек напоминания", e);
        }
        ReminderSettings defaults = new ReminderSettings();
        defaults.setType(type);
        return defaults;
    }

    public void save(ReminderSettings s) {
        String sql = """
            INSERT INTO reminder_settings (type, applies_to, days_before, remind_on_day)
            VALUES (?, ?, ?, ?)
            ON CONFLICT(type) DO UPDATE SET
                applies_to    = excluded.applies_to,
                days_before   = excluded.days_before,
                remind_on_day = excluded.remind_on_day
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, s.getType());
            ps.setString(2, s.getAppliesTo());
            ps.setString(3, s.getDaysBefore());
            ps.setInt(4, s.isRemindOnDay() ? 1 : 0);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Ошибка сохранения настроек напоминания", e);
        }
    }

    public List<ReminderSettings> findAll() {
        List<ReminderSettings> list = new ArrayList<>();
        String sql = "SELECT * FROM reminder_settings";
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            log.error("Ошибка загрузки всех настроек напоминаний", e);
        }
        return list;
    }

    private ReminderSettings mapRow(ResultSet rs) throws SQLException {
        ReminderSettings s = new ReminderSettings();
        s.setId(rs.getInt("id"));
        s.setType(rs.getString("type"));
        s.setAppliesTo(rs.getString("applies_to"));
        s.setDaysBefore(rs.getString("days_before"));
        s.setRemindOnDay(rs.getInt("remind_on_day") == 1);
        return s;
    }
}
