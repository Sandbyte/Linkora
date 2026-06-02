package com.linkora.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Contact {

    private int id;
    private String firstName;
    private String lastName;
    private String phone;
    private String email;
    private String company;
    private String jobTitle;
    private LocalDate birthday;
    private String notes;
    private String avatarPath;
    private LocalDate createdAt;
    private LocalDate lastInteraction;
    private LocalDate meetDate;
    private String phone2;
    private String address;
    private String interests;

    private List<Tag> tags = new ArrayList<>();

    public Contact() {
        this.createdAt = LocalDate.now();
    }

    public Contact(String firstName, String lastName) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.createdAt = LocalDate.now();
    }

    public String getFullName() {
        String first = firstName != null ? firstName : "";
        String last = lastName != null ? lastName : "";
        return (first + " " + last).trim();
    }

    public String getInitials() {
        String f = (firstName != null && !firstName.isEmpty()) ? String.valueOf(firstName.charAt(0)) : "";
        String l = (lastName != null && !lastName.isEmpty()) ? String.valueOf(lastName.charAt(0)) : "";
        return (f + l).toUpperCase();
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getCompany() { return company; }
    public void setCompany(String company) { this.company = company; }

    public String getJobTitle() { return jobTitle; }
    public void setJobTitle(String jobTitle) { this.jobTitle = jobTitle; }

    public LocalDate getBirthday() { return birthday; }
    public void setBirthday(LocalDate birthday) { this.birthday = birthday; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getAvatarPath() { return avatarPath; }
    public void setAvatarPath(String avatarPath) { this.avatarPath = avatarPath; }

    public LocalDate getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDate createdAt) { this.createdAt = createdAt; }

    public LocalDate getLastInteraction() { return lastInteraction; }
    public void setLastInteraction(LocalDate lastInteraction) { this.lastInteraction = lastInteraction; }

    public LocalDate getMeetDate() { return meetDate; }
    public void setMeetDate(LocalDate meetDate) { this.meetDate = meetDate; }

    public String getPhone2() { return phone2; }
    public void setPhone2(String phone2) { this.phone2 = phone2; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getInterests() { return interests; }
    public void setInterests(String interests) { this.interests = interests; }

    public List<Tag> getTags() { return tags; }
    public void setTags(List<Tag> tags) { this.tags = tags; }

    @Override
    public String toString() { return getFullName(); }
}
