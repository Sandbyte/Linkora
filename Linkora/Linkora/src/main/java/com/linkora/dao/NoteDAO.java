package com.linkora.dao;

import com.linkora.model.Note;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class NoteDAO {

    private static final Logger log = LoggerFactory.getLogger(NoteDAO.class);

    private final Connection connection;

    public NoteDAO() {
        this.connection = DatabaseManager.getInstance().getConnection();
    }

    public Note insert(Note note) {
        String sql = """
            INSERT INTO notes (contact_id, title, content, created_at, updated_at)
            VALUES (?, ?, ?, ?, ?)
        """;
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, note.getContactId());
            ps.setString(2, note.getTitle());
            ps.setString(3, note.getContent());
            ps.setString(4, note.getCreatedAt().toString());
            ps.setString(5, note.getUpdatedAt().toString());
            ps.executeUpdate();

            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) note.setId(keys.getInt(1));
        } catch (SQLException e) {
            log.error("Ошибка добавления заметки", e);
        }
        return note;
    }

    public void update(Note note) {
        String sql = "UPDATE notes SET title = ?, content = ?, updated_at = ? WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, note.getTitle());
            ps.setString(2, note.getContent());
            ps.setString(3, LocalDateTime.now().toString());
            ps.setInt(4, note.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Ошибка обновления заметки", e);
        }
    }

    public void delete(int id) {
        String sql = "DELETE FROM notes WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Ошибка удаления заметки", e);
        }
    }

    public List<Note> findByContactId(int contactId) {
        List<Note> list = new ArrayList<>();
        String sql = "SELECT * FROM notes WHERE contact_id = ? ORDER BY updated_at DESC";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, contactId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            log.error("Ошибка получения заметок", e);
        }
        return list;
    }

    public Set<Integer> findContactIdsContaining(String query) {
        Set<Integer> ids = new HashSet<>();
        String sql = "SELECT DISTINCT contact_id FROM notes WHERE content LIKE ? OR title LIKE ?";
        String pattern = "%" + query + "%";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) ids.add(rs.getInt("contact_id"));
        } catch (SQLException e) {
            log.error("Ошибка поиска по заметкам", e);
        }
        return ids;
    }

    public int countContactsWithNotes() {
        String sql = "SELECT COUNT(DISTINCT contact_id) FROM notes";
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            log.error("Ошибка подсчёта заметок", e);
        }
        return 0;
    }

    private Note mapRow(ResultSet rs) throws SQLException {
        Note note = new Note();
        note.setId(rs.getInt("id"));
        note.setContactId(rs.getInt("contact_id"));
        note.setTitle(rs.getString("title"));
        note.setContent(rs.getString("content"));
        note.setCreatedAt(LocalDateTime.parse(rs.getString("created_at")));
        note.setUpdatedAt(LocalDateTime.parse(rs.getString("updated_at")));
        return note;
    }
}
