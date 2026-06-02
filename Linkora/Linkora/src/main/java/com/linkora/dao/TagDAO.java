package com.linkora.dao;

import com.linkora.model.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.sql.*;
import java.util.*;

public class TagDAO {

    private static final Logger log = LoggerFactory.getLogger(TagDAO.class);

    private final Connection connection;

    public TagDAO() {
        this.connection = DatabaseManager.getInstance().getConnection();
    }

    public List<Tag> findAll() {
        List<Tag> list = new ArrayList<>();
        String sql = "SELECT * FROM tags ORDER BY name";
        try (Statement st = connection.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            log.error("Ошибка загрузки меток", e);
        }
        return list;
    }

    public Tag insert(Tag tag) {
        String sql = "INSERT INTO tags (name, color) VALUES (?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, tag.getName());
            ps.setString(2, tag.getColor());
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) tag.setId(keys.getInt(1));
        } catch (SQLException e) {
            log.error("Ошибка создания метки", e);
        }
        return tag;
    }

    public void update(Tag tag) {
        String sql = "UPDATE tags SET name = ?, color = ? WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, tag.getName());
            ps.setString(2, tag.getColor());
            ps.setInt(3, tag.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Ошибка обновления метки", e);
        }
    }

    public void delete(int id) {
        String sql = "DELETE FROM tags WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Ошибка удаления метки", e);
        }
    }

    public List<Tag> findByContactId(int contactId) {
        List<Tag> list = new ArrayList<>();
        String sql = """
            SELECT t.* FROM tags t
            JOIN contact_tags ct ON t.id = ct.tag_id
            WHERE ct.contact_id = ?
            ORDER BY t.name
        """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, contactId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            log.error("Ошибка загрузки меток контакта", e);
        }
        return list;
    }

    public void addTagToContact(int contactId, int tagId) {
        String sql = "INSERT OR IGNORE INTO contact_tags (contact_id, tag_id) VALUES (?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, contactId);
            ps.setInt(2, tagId);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Ошибка привязки метки", e);
        }
    }

    public void removeTagFromContact(int contactId, int tagId) {
        String sql = "DELETE FROM contact_tags WHERE contact_id = ? AND tag_id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, contactId);
            ps.setInt(2, tagId);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Ошибка удаления метки контакта", e);
        }
    }

    public void setTagsForContact(int contactId, List<Tag> tags) {
        try {
            connection.setAutoCommit(false);
            try (PreparedStatement ps = connection.prepareStatement(
                    "DELETE FROM contact_tags WHERE contact_id = ?")) {
                ps.setInt(1, contactId);
                ps.executeUpdate();
            }
            String insertSql = "INSERT OR IGNORE INTO contact_tags (contact_id, tag_id) VALUES (?, ?)";
            try (PreparedStatement ps = connection.prepareStatement(insertSql)) {
                for (Tag tag : tags) {
                    ps.setInt(1, contactId);
                    ps.setInt(2, tag.getId());
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            connection.commit();
        } catch (SQLException e) {
            log.error("Ошибка сохранения меток контакта, откат транзакции", e);
            try { connection.rollback(); } catch (SQLException ex) { log.error("Ошибка отката", ex); }
        } finally {
            try { connection.setAutoCommit(true); } catch (SQLException ex) { log.error("Ошибка восстановления autoCommit", ex); }
        }
    }

    /** Map tagId → count of contacts with that tag */
    public Map<Integer, Integer> getContactCountsByTag() {
        Map<Integer, Integer> map = new HashMap<>();
        String sql = "SELECT tag_id, COUNT(*) as cnt FROM contact_tags GROUP BY tag_id";
        try (Statement st = connection.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                map.put(rs.getInt("tag_id"), rs.getInt("cnt"));
            }
        } catch (SQLException e) {
            log.error("Ошибка подсчёта меток", e);
        }
        return map;
    }

    /** Load tags for ALL contacts in one query. Returns Map<contactId, List<Tag>> */
    public Map<Integer, List<Tag>> loadAllContactTags() {
        Map<Integer, List<Tag>> map = new HashMap<>();
        String sql = "SELECT ct.contact_id, t.id, t.name, t.color FROM contact_tags ct JOIN tags t ON ct.tag_id = t.id";
        try (Statement st = connection.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                int contactId = rs.getInt("contact_id");
                Tag tag = new Tag();
                tag.setId(rs.getInt("id"));
                tag.setName(rs.getString("name"));
                tag.setColor(rs.getString("color"));
                map.computeIfAbsent(contactId, k -> new ArrayList<>()).add(tag);
            }
        } catch (SQLException e) {
            log.error("Ошибка загрузки меток", e);
        }
        return map;
    }

    private Tag mapRow(ResultSet rs) throws SQLException {
        Tag t = new Tag();
        t.setId(rs.getInt("id"));
        t.setName(rs.getString("name"));
        t.setColor(rs.getString("color"));
        return t;
    }
}
