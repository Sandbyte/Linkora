package com.linkora.model;

import java.time.LocalDateTime;

public class Reminder {

    private int id;
    private int contactId;
    private String title;
    private String description;
    private LocalDateTime remindAt;
    private boolean completed;
    private String repeatType; // "none", "daily", "weekly", "monthly", "yearly"

    public Reminder() {
        this.completed = false;
        this.repeatType = "none";
    }

    public Reminder(int contactId, String title, LocalDateTime remindAt) {
        this.contactId = contactId;
        this.title = title;
        this.remindAt = remindAt;
        this.completed = false;
        this.repeatType = "none";
    }

    public boolean isOverdue() {
        return !completed && remindAt != null && remindAt.isBefore(LocalDateTime.now());
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getContactId() { return contactId; }
    public void setContactId(int contactId) { this.contactId = contactId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDateTime getRemindAt() { return remindAt; }
    public void setRemindAt(LocalDateTime remindAt) { this.remindAt = remindAt; }

    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }

    public String getRepeatType() { return repeatType; }
    public void setRepeatType(String repeatType) { this.repeatType = repeatType; }

    @Override
    public String toString() {
        return title != null ? title : "Напоминание";
    }
}
