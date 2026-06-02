package com.linkora.model;

public class ReminderSettings {
    private int id;
    private String type;       // "birthday" or "anniversary"
    private String appliesTo;  // "all", "label:ID", "contacts:1,2,3"
    private String daysBefore; // comma-separated: "3,7,14"
    private boolean remindOnDay;

    public ReminderSettings() {
        this.appliesTo = "all";
        this.daysBefore = "7";
        this.remindOnDay = true;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getAppliesTo() { return appliesTo; }
    public void setAppliesTo(String appliesTo) { this.appliesTo = appliesTo; }

    public String getDaysBefore() { return daysBefore; }
    public void setDaysBefore(String daysBefore) { this.daysBefore = daysBefore; }

    public boolean isRemindOnDay() { return remindOnDay; }
    public void setRemindOnDay(boolean remindOnDay) { this.remindOnDay = remindOnDay; }
}
