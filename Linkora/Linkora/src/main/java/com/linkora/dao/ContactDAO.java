package com.linkora.dao;

import com.linkora.model.Contact;
import com.linkora.model.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ContactDAO {

    private static final Logger log = LoggerFactory.getLogger(ContactDAO.class);

    private final Connection connection;

    public ContactDAO() {
        this.connection = DatabaseManager.getInstance().getConnection();
    }

    public Contact insert(Contact contact) {
        String sql = """
            INSERT INTO contacts
            (first_name, last_name, phone, email, company, job_title,
             birthday, notes, avatar_path, last_interaction, created_at,
             meet_date, phone2, address, interests)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, contact.getFirstName());
            ps.setString(2, contact.getLastName());
            ps.setString(3, contact.getPhone());
            ps.setString(4, contact.getEmail());
            ps.setString(5, contact.getCompany());
            ps.setString(6, contact.getJobTitle());
            ps.setString(7, contact.getBirthday() != null ? contact.getBirthday().toString() : null);
            ps.setString(8, contact.getNotes());
            ps.setString(9, contact.getAvatarPath());
            ps.setString(10, contact.getLastInteraction() != null ? contact.getLastInteraction().toString() : null);
            ps.setString(11, contact.getCreatedAt().toString());
            ps.setString(12, contact.getMeetDate() != null ? contact.getMeetDate().toString() : null);
            ps.setString(13, contact.getPhone2());
            ps.setString(14, contact.getAddress());
            ps.setString(15, contact.getInterests());
            ps.executeUpdate();

            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) contact.setId(keys.getInt(1));
        } catch (SQLException e) {
            log.error("Ошибка добавления контакта", e);
        }
        return contact;
    }

    public void update(Contact contact) {
        String sql = """
            UPDATE contacts SET
                first_name = ?, last_name = ?, phone = ?, email = ?,
                company = ?, job_title = ?, birthday = ?, notes = ?,
                avatar_path = ?, last_interaction = ?,
                meet_date = ?, phone2 = ?, address = ?, interests = ?
            WHERE id = ?
        """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, contact.getFirstName());
            ps.setString(2, contact.getLastName());
            ps.setString(3, contact.getPhone());
            ps.setString(4, contact.getEmail());
            ps.setString(5, contact.getCompany());
            ps.setString(6, contact.getJobTitle());
            ps.setString(7, contact.getBirthday() != null ? contact.getBirthday().toString() : null);
            ps.setString(8, contact.getNotes());
            ps.setString(9, contact.getAvatarPath());
            ps.setString(10, contact.getLastInteraction() != null ? contact.getLastInteraction().toString() : null);
            ps.setString(11, contact.getMeetDate() != null ? contact.getMeetDate().toString() : null);
            ps.setString(12, contact.getPhone2());
            ps.setString(13, contact.getAddress());
            ps.setString(14, contact.getInterests());
            ps.setInt(15, contact.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Ошибка обновления контакта", e);
        }
    }

    public void delete(int id) {
        String sql = "DELETE FROM contacts WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Ошибка удаления контакта", e);
        }
    }

    public Contact findById(int id) {
        String sql = "SELECT * FROM contacts WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRow(rs);
        } catch (SQLException e) {
            log.error("Ошибка поиска контакта", e);
        }
        return null;
    }

    public List<Contact> findAll() {
        List<Contact> list = new ArrayList<>();
        String sql = "SELECT * FROM contacts ORDER BY first_name, last_name";
        try (Statement st = connection.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            log.error("Ошибка получения контактов", e);
        }
        return list;
    }

    /** findAll() + bulk-load tags in 2 queries */
    public List<Contact> findAllWithTags() {
        List<Contact> list = findAll();
        TagDAO tagDAO = new TagDAO();
        Map<Integer, List<Tag>> tagMap = tagDAO.loadAllContactTags();
        for (Contact c : list) {
            c.setTags(tagMap.getOrDefault(c.getId(), new ArrayList<>()));
        }
        return list;
    }

    public List<Contact> search(String query) {
        List<Contact> list = new ArrayList<>();
        String sql = """
            SELECT * FROM contacts
            WHERE first_name LIKE ? OR last_name LIKE ?
               OR phone LIKE ? OR email LIKE ? OR company LIKE ?
            ORDER BY first_name, last_name
        """;
        String pattern = "%" + query + "%";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            for (int i = 1; i <= 5; i++) ps.setString(i, pattern);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            log.error("Ошибка поиска контактов", e);
        }
        return list;
    }

    public List<Contact> findByTagId(int tagId) {
        List<Contact> list = new ArrayList<>();
        String sql = """
            SELECT c.* FROM contacts c
            JOIN contact_tags ct ON c.id = ct.contact_id
            WHERE ct.tag_id = ?
            ORDER BY c.first_name, c.last_name
        """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, tagId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            log.error("Ошибка фильтрации по метке", e);
        }
        return list;
    }

    public boolean existsByPhoneOrEmail(String phone, String email) {
        boolean hasPhone = phone != null && !phone.isBlank();
        boolean hasEmail = email != null && !email.isBlank();
        if (!hasPhone && !hasEmail) return false;

        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM contacts WHERE ");
        List<String> conds = new ArrayList<>();
        if (hasPhone) conds.add("phone = ?");
        if (hasEmail) conds.add("email = ?");
        sql.append(String.join(" OR ", conds));

        try (PreparedStatement ps = connection.prepareStatement(sql.toString())) {
            int idx = 1;
            if (hasPhone) ps.setString(idx++, phone.trim());
            if (hasEmail) ps.setString(idx++, email.trim());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1) > 0;
        } catch (SQLException e) {
            log.error("Ошибка проверки дубликата", e);
        }
        return false;
    }

    public boolean existsByName(String firstName, String lastName) {
        String sql = "SELECT COUNT(*) FROM contacts " +
                     "WHERE LOWER(TRIM(first_name)) = LOWER(TRIM(?)) " +
                     "AND LOWER(TRIM(COALESCE(last_name,''))) = LOWER(TRIM(COALESCE(?,'')))";;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, firstName != null ? firstName : "");
            ps.setString(2, lastName != null ? lastName : "");
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1) > 0;
        } catch (SQLException e) {
            log.error("Ошибка проверки по имени", e);
        }
        return false;
    }

    public void deleteAll() {
        try (Statement st = connection.createStatement()) {
            st.executeUpdate("DELETE FROM contacts");
        } catch (SQLException e) {
            log.error("Ошибка удаления всех контактов", e);
        }
    }

    private Contact mapRow(ResultSet rs) throws SQLException {
        Contact c = new Contact();
        c.setId(rs.getInt("id"));
        c.setFirstName(rs.getString("first_name"));
        c.setLastName(rs.getString("last_name"));
        c.setPhone(rs.getString("phone"));
        c.setEmail(rs.getString("email"));
        c.setCompany(rs.getString("company"));
        c.setJobTitle(rs.getString("job_title"));
        c.setNotes(rs.getString("notes"));
        c.setAvatarPath(rs.getString("avatar_path"));

        String birthday = rs.getString("birthday");
        if (birthday != null) c.setBirthday(LocalDate.parse(birthday));

        String lastInteraction = rs.getString("last_interaction");
        if (lastInteraction != null) c.setLastInteraction(LocalDate.parse(lastInteraction));

        String createdAt = rs.getString("created_at");
        if (createdAt != null) c.setCreatedAt(LocalDate.parse(createdAt));

        String meetDate = rs.getString("meet_date");
        if (meetDate != null) c.setMeetDate(LocalDate.parse(meetDate));
        c.setPhone2(rs.getString("phone2"));
        c.setAddress(rs.getString("address"));
        c.setInterests(rs.getString("interests"));

        return c;
    }
}
