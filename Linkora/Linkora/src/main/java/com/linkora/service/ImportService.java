package com.linkora.service;

import com.linkora.dao.ContactDAO;
import com.linkora.dao.DatabaseManager;
import com.linkora.model.Contact;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.HashSet;

public class ImportService {

    private static final Logger log = LoggerFactory.getLogger(ImportService.class);

    private final ContactDAO contactDAO = new ContactDAO();

    public List<Contact> parseVCard(File file) throws IOException {
        List<String> lines = readAndUnfold(file);
        List<Contact> contacts = new ArrayList<>();
        Map<String, String> card = null;

        for (String line : lines) {
            if (line.equalsIgnoreCase("BEGIN:VCARD")) {
                card = new LinkedHashMap<>();
            } else if (line.equalsIgnoreCase("END:VCARD")) {
                if (card != null) {
                    Contact c = mapToContact(card);
                    if (c != null) contacts.add(c);
                    card = null;
                }
            } else if (card != null && !line.isBlank()) {
                parseLine(line, card);
            }
        }
        return contacts;
    }

    public int countContacts(File file) {
        try {
            byte[] raw = Files.readAllBytes(file.toPath());
            int offset = hasBom(raw) ? 3 : 0;
            String content = new String(raw, offset, raw.length - offset, StandardCharsets.UTF_8);
            int count = 0, idx = 0;
            String needle = "BEGIN:VCARD";
            while ((idx = content.toUpperCase(Locale.ROOT).indexOf(needle, idx)) >= 0) {
                count++;
                idx += needle.length();
            }
            return count;
        } catch (IOException e) {
            return 0;
        }
    }

    public ImportResult importContacts(List<Contact> contacts) {
        int imported = 0, skipped = 0;
        List<String> skippedNames = new ArrayList<>();
        Set<String> seenKeys = new HashSet<>();

        Connection conn = DatabaseManager.getInstance().getConnection();
        try {
            conn.setAutoCommit(false);

            for (Contact c : contacts) {
                boolean hasPhone = c.getPhone() != null && !c.getPhone().isBlank();
                boolean hasEmail = c.getEmail() != null && !c.getEmail().isBlank();

                String batchKey;
                if (hasPhone) {
                    batchKey = "p:" + c.getPhone().trim().replaceAll("[^\\d+]", "").toLowerCase();
                } else if (hasEmail) {
                    batchKey = "e:" + c.getEmail().trim().toLowerCase();
                } else {
                    String ln = c.getLastName() != null ? c.getLastName().trim().toLowerCase() : "";
                    batchKey = "n:" + c.getFirstName().trim().toLowerCase() + "|" + ln;
                }

                if (!seenKeys.add(batchKey)) {
                    skipped++;
                    skippedNames.add(c.getFullName());
                    continue;
                }

                boolean isDuplicate;
                if (hasPhone || hasEmail) {
                    isDuplicate = contactDAO.existsByPhoneOrEmail(c.getPhone(), c.getEmail());
                } else {
                    isDuplicate = contactDAO.existsByName(c.getFirstName(), c.getLastName());
                }

                if (isDuplicate) {
                    skipped++;
                    skippedNames.add(c.getFullName());
                } else {
                    contactDAO.insert(c);
                    imported++;
                }
            }

            conn.commit();
        } catch (Exception e) {
            log.error("Ошибка импорта контактов, откат транзакции", e);
            try { conn.rollback(); } catch (SQLException ex) { log.error("Ошибка отката", ex); }
        } finally {
            try { conn.setAutoCommit(true); } catch (SQLException ex) { log.error("Ошибка восстановления autoCommit", ex); }
        }

        return new ImportResult(imported, skipped, skippedNames);
    }

    // ── Private helpers ───────────────────────────────────────────

    private void parseLine(String line, Map<String, String> card) {
        int colonIdx = line.indexOf(':');
        if (colonIdx <= 0) return;

        String rawKey = line.substring(0, colonIdx).toUpperCase(Locale.ROOT);
        String value = line.substring(colonIdx + 1);

        String[] keyParts = rawKey.split(";");
        String baseKey = keyParts[0];

        boolean isQP = false;
        Charset charset = StandardCharsets.UTF_8;
        for (String part : keyParts) {
            if (part.equals("ENCODING=QUOTED-PRINTABLE") || part.equals("QUOTED-PRINTABLE")) isQP = true;
            if (part.startsWith("CHARSET=")) {
                try { charset = Charset.forName(part.substring(8)); } catch (Exception ignored) {}
            }
        }
        if (isQP) value = decodeQuotedPrintable(value, charset);
        value = value.trim();

        if ("TEL".equals(baseKey) || "EMAIL".equals(baseKey)) {
            card.putIfAbsent(baseKey, value);
        } else {
            card.putIfAbsent(baseKey, value);
        }
    }

    private List<String> readAndUnfold(File file) throws IOException {
        byte[] raw = Files.readAllBytes(file.toPath());
        int offset = hasBom(raw) ? 3 : 0;
        String content = new String(raw, offset, raw.length - offset, StandardCharsets.UTF_8);
        String[] rawLines = content.split("\r?\n", -1);

        List<String> unfolded = new ArrayList<>();
        for (String rawLine : rawLines) {
            if (!rawLine.isEmpty() && (rawLine.charAt(0) == ' ' || rawLine.charAt(0) == '\t')) {
                if (!unfolded.isEmpty()) {
                    unfolded.set(unfolded.size() - 1, unfolded.get(unfolded.size() - 1) + rawLine.substring(1));
                }
            } else {
                unfolded.add(rawLine);
            }
        }
        return unfolded;
    }

    private Contact mapToContact(Map<String, String> card) {
        Contact c = new Contact();

        String fn = card.get("FN");
        if (fn != null && !fn.isBlank()) {
            String[] parts = fn.trim().split("\\s+", 2);
            c.setFirstName(parts[0]);
            if (parts.length > 1) c.setLastName(parts[1]);
        } else {
            String n = card.get("N");
            if (n != null) {
                // N: LastName;FirstName;Additional;Prefix;Suffix
                String[] parts = n.split(";", -1);
                String last = parts.length > 0 ? parts[0].trim() : "";
                String first = parts.length > 1 ? parts[1].trim() : "";
                if (!first.isEmpty()) {
                    c.setFirstName(first);
                    if (!last.isEmpty()) c.setLastName(last);
                } else if (!last.isEmpty()) {
                    c.setFirstName(last);
                }
            }
        }

        if (c.getFirstName() == null || c.getFirstName().isBlank()) return null;

        String phone = card.get("TEL");
        c.setPhone(phone != null && !phone.isBlank() ? phone : null);

        String email = card.get("EMAIL");
        c.setEmail(email != null && !email.isBlank() ? email : null);

        String org = card.get("ORG");
        if (org != null && !org.isBlank()) c.setCompany(org.split(";")[0].trim());

        String title = card.get("TITLE");
        c.setJobTitle(title != null && !title.isBlank() ? title : null);

        String bday = card.get("BDAY");
        if (bday != null && !bday.isBlank()) c.setBirthday(parseBirthday(bday));

        return c;
    }

    private LocalDate parseBirthday(String bday) {
        bday = bday.trim();
        try {
            if (bday.length() == 10 && bday.contains("-"))
                return LocalDate.parse(bday, DateTimeFormatter.ISO_LOCAL_DATE);
            String digits = bday.replace("-", "").replace("--", "");
            if (digits.length() == 8)
                return LocalDate.parse(digits, DateTimeFormatter.BASIC_ISO_DATE);
        } catch (DateTimeParseException ignored) {}
        return null;
    }

    private String decodeQuotedPrintable(String encoded, Charset charset) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            char[] chars = encoded.toCharArray();
            int i = 0;
            while (i < chars.length) {
                if (chars[i] == '=' && i + 2 < chars.length) {
                    int hi = Character.digit(chars[i + 1], 16);
                    int lo = Character.digit(chars[i + 2], 16);
                    if (hi >= 0 && lo >= 0) { baos.write((hi << 4) | lo); i += 3; continue; }
                }
                baos.write(chars[i++]);
            }
            return baos.toString(charset);
        } catch (Exception e) {
            return encoded;
        }
    }

    private boolean hasBom(byte[] raw) {
        return raw.length >= 3
            && (raw[0] & 0xFF) == 0xEF
            && (raw[1] & 0xFF) == 0xBB
            && (raw[2] & 0xFF) == 0xBF;
    }
}
