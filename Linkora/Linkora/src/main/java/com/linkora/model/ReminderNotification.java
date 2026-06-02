package com.linkora.model;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class ReminderNotification {
    private final Contact contact;
    private final String type;       // "birthday" or "anniversary"
    private final int daysUntil;     // 0 = today, n = in n days
    private final LocalDate eventDate; // next occurrence date

    public ReminderNotification(Contact contact, String type, int daysUntil, LocalDate eventDate) {
        this.contact = contact;
        this.type = type;
        this.daysUntil = daysUntil;
        this.eventDate = eventDate;
    }

    public String getMessage() {
        String event = type.equals("birthday") ? "день рождения" : "годовщина знакомства";
        if (daysUntil == 0) return "Сегодня " + event + " — " + contact.getFullName() + "!";
        String dateStr = eventDate != null
            ? eventDate.format(DateTimeFormatter.ofPattern("d MMM", new Locale("ru"))) : "";
        return "Через " + daysUntil + " дн.: " + event + " — " + contact.getFullName()
            + (dateStr.isEmpty() ? "" : " (" + dateStr + ")");
    }

    public String getIcon() {
        return type.equals("birthday") ? "🎂" : "📅";
    }

    public Contact getContact() { return contact; }
    public String getType() { return type; }
    public int getDaysUntil() { return daysUntil; }
    public LocalDate getEventDate() { return eventDate; }
}
