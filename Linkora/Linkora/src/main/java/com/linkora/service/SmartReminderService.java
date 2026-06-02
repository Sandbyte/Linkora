package com.linkora.service;

import com.linkora.dao.ContactDAO;
import com.linkora.dao.ReminderSettingsDAO;
import com.linkora.dao.TagDAO;
import com.linkora.model.Contact;
import com.linkora.model.ReminderNotification;
import com.linkora.model.ReminderSettings;
import javafx.application.Platform;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class SmartReminderService {

    private ScheduledExecutorService scheduler;
    private final ContactDAO contactDAO = new ContactDAO();
    private final TagDAO tagDAO = new TagDAO();
    private final ReminderSettingsDAO reminderSettingsDAO = new ReminderSettingsDAO();

    public void start(Consumer<List<ReminderNotification>> onNotifications) {
        // Startup check — on JavaFX thread for DB access safety
        Platform.runLater(() -> {
            List<ReminderNotification> notifs = checkTodaysReminders();
            if (!notifs.isEmpty()) onNotifications.accept(notifs);
        });

        // Daily check at 9 AM
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "reminder-scheduler");
            t.setDaemon(true);
            return t;
        });

        long initialDelay = computeSecondsUntil9AM();
        scheduler.scheduleAtFixedRate(
            () -> Platform.runLater(() -> {
                List<ReminderNotification> notifs = checkTodaysReminders();
                if (!notifs.isEmpty()) onNotifications.accept(notifs);
            }),
            initialDelay, 24L * 60 * 60, TimeUnit.SECONDS
        );
    }

    public void stop() {
        if (scheduler != null) scheduler.shutdownNow();
    }

    private List<ReminderNotification> checkTodaysReminders() {
        List<ReminderNotification> result = new ArrayList<>();
        LocalDate today = LocalDate.now();

        for (String type : new String[]{"birthday", "anniversary"}) {
            ReminderSettings settings = reminderSettingsDAO.findByType(type);
            if (settings.getDaysBefore() == null || settings.getDaysBefore().isBlank()) continue;

            List<Contact> targets = resolveTargets(settings);

            // Parse days list
            List<Integer> daysList = new ArrayList<>();
            for (String part : settings.getDaysBefore().split(",")) {
                try {
                    int d = Integer.parseInt(part.trim());
                    if (d >= 0) daysList.add(d);
                } catch (NumberFormatException ignored) {}
            }
            if (settings.isRemindOnDay() && !daysList.contains(0)) {
                daysList.add(0);
            }

            for (Contact contact : targets) {
                LocalDate eventDate = "birthday".equals(type)
                    ? contact.getBirthday()
                    : contact.getMeetDate();

                if (eventDate == null) continue;

                LocalDate nextOccurrence = getNextOccurrence(eventDate);
                long daysUntil = ChronoUnit.DAYS.between(today, nextOccurrence);

                if (daysList.contains((int) daysUntil)) {
                    result.add(new ReminderNotification(contact, type, (int) daysUntil, nextOccurrence));
                }
            }
        }

        return result;
    }

    private List<Contact> resolveTargets(ReminderSettings settings) {
        String appliesTo = settings.getAppliesTo();
        if (appliesTo == null || "all".equals(appliesTo)) {
            return contactDAO.findAllWithTags();
        } else if (appliesTo.startsWith("label:")) {
            try {
                int tagId = Integer.parseInt(appliesTo.substring("label:".length()).trim());
                return contactDAO.findByTagId(tagId);
            } catch (NumberFormatException e) {
                return contactDAO.findAllWithTags();
            }
        } else if (appliesTo.startsWith("contacts:")) {
            String idsPart = appliesTo.substring("contacts:".length());
            List<Contact> list = new ArrayList<>();
            for (String part : idsPart.split(",")) {
                try {
                    int id = Integer.parseInt(part.trim());
                    Contact c = contactDAO.findById(id);
                    if (c != null) list.add(c);
                } catch (NumberFormatException ignored) {}
            }
            return list;
        }
        return contactDAO.findAllWithTags();
    }

    private LocalDate getNextOccurrence(LocalDate eventDate) {
        LocalDate today = LocalDate.now();
        LocalDate thisYear = eventDate.withYear(today.getYear());
        return thisYear.isBefore(today) ? thisYear.plusYears(1) : thisYear;
    }

    private long computeSecondsUntil9AM() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime next9 = now.toLocalDate().atTime(9, 0);
        if (!now.isBefore(next9)) next9 = next9.plusDays(1);
        return ChronoUnit.SECONDS.between(now, next9);
    }
}
