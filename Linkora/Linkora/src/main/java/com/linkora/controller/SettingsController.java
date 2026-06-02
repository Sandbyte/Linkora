package com.linkora.controller;

import com.linkora.dao.ContactDAO;
import com.linkora.dao.ReminderSettingsDAO;
import com.linkora.dao.TagDAO;
import com.linkora.model.Contact;
import com.linkora.model.ReminderSettings;
import com.linkora.model.Tag;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.*;

import java.util.ArrayList;
import java.util.List;
import java.util.prefs.Preferences;
import java.util.stream.Collectors;

public class SettingsController {

    // Tab items
    @FXML private HBox tabReminders;
    @FXML private HBox tabAppearance;
    @FXML private HBox tabAbout;
    @FXML private HBox tabData;

    // Panes
    @FXML private ScrollPane remindersPane;
    @FXML private VBox appearancePane;
    @FXML private VBox aboutPane;
    @FXML private VBox dataPane;

    // Birthday section
    @FXML private RadioButton birthdayRadioAll;
    @FXML private RadioButton birthdayRadioLabel;
    @FXML private RadioButton birthdayRadioContacts;
    @FXML private HBox birthdayLabelBox;
    @FXML private ComboBox<Tag> birthdayLabelCombo;
    @FXML private VBox birthdayContactsBox;
    @FXML private TextField birthdayContactSearch;
    @FXML private FlowPane birthdaySelectedContactsFlow;
    @FXML private TextField birthdayDaysField;
    @FXML private FlowPane birthdayChipsFlow;
    @FXML private CheckBox birthdayRemindOnDay;
    @FXML private Label birthdaySavedLabel;

    // Events section
    @FXML private TextField eventDaysField;
    @FXML private FlowPane eventChipsFlow;
    @FXML private CheckBox eventRemindOnDay;
    @FXML private Label eventSavedLabel;

    // Anniversary section
    @FXML private RadioButton anniversaryRadioAll;
    @FXML private RadioButton anniversaryRadioLabel;
    @FXML private RadioButton anniversaryRadioContacts;
    @FXML private HBox anniversaryLabelBox;
    @FXML private ComboBox<Tag> anniversaryLabelCombo;
    @FXML private VBox anniversaryContactsBox;
    @FXML private TextField anniversaryContactSearch;
    @FXML private FlowPane anniversarySelectedContactsFlow;
    @FXML private TextField anniversaryDaysField;
    @FXML private FlowPane anniversaryChipsFlow;
    @FXML private CheckBox anniversaryRemindOnDay;
    @FXML private Label anniversarySavedLabel;

    // Appearance
    @FXML private StackPane settingsToggleTrack;
    @FXML private Region settingsToggleThumb;

    // State
    private final List<Integer> birthdayDaysList = new ArrayList<>();
    private final List<Integer> anniversaryDaysList = new ArrayList<>();
    private final List<Integer> eventDaysList = new ArrayList<>();
    private final List<Integer> birthdaySelectedContactIds = new ArrayList<>();
    private final List<Integer> anniversarySelectedContactIds = new ArrayList<>();

    private boolean settingsDarkMode;
    private Runnable onThemeChanged;
    private Runnable onContactsDeleted;

    private final ReminderSettingsDAO reminderSettingsDAO = new ReminderSettingsDAO();
    private final TagDAO tagDAO = new TagDAO();
    private final ContactDAO contactDAO = new ContactDAO();
    private static final Preferences PREFS = Preferences.userRoot().node("com/linkora");

    public void setOnThemeChanged(Runnable r) { this.onThemeChanged = r; }

    public void setOnContactsDeleted(Runnable r) { this.onContactsDeleted = r; }

    @FXML
    public void initialize() {
        setupBirthdaySection();
        setupAnniversarySection();
        setupAppearanceSection();
        loadSettings();
    }

    private void loadEventSettings() {
        ReminderSettings s = reminderSettingsDAO.findByType("event");
        eventDaysList.clear();
        eventChipsFlow.getChildren().clear();
        String daysBefore = s.getDaysBefore();
        if (daysBefore != null && !daysBefore.isBlank()) {
            for (String part : daysBefore.split(",")) {
                try {
                    int d = Integer.parseInt(part.trim());
                    if (d > 0 && !eventDaysList.contains(d)) {
                        eventDaysList.add(d);
                        addDayChip(eventChipsFlow, eventDaysList, d, "event");
                    }
                } catch (NumberFormatException ignored) {}
            }
        }
        eventRemindOnDay.setSelected(s.isRemindOnDay());
    }

    private void setupBirthdaySection() {
        birthdayRadioAll.selectedProperty().addListener((obs, old, val) -> {
            if (val) { showHide(birthdayLabelBox, false); showHide(birthdayContactsBox, false); }
        });
        birthdayRadioLabel.selectedProperty().addListener((obs, old, val) -> {
            if (val) { showHide(birthdayLabelBox, true); showHide(birthdayContactsBox, false); }
        });
        birthdayRadioContacts.selectedProperty().addListener((obs, old, val) -> {
            if (val) { showHide(birthdayLabelBox, false); showHide(birthdayContactsBox, true); }
        });

        List<Tag> tags = tagDAO.findAll();
        birthdayLabelCombo.getItems().addAll(tags);
        if (!tags.isEmpty()) birthdayLabelCombo.getSelectionModel().selectFirst();

        setupContactSearch(birthdayContactSearch, birthdaySelectedContactsFlow,
            birthdaySelectedContactIds, "birthday");
    }

    private void setupAnniversarySection() {
        anniversaryRadioAll.selectedProperty().addListener((obs, old, val) -> {
            if (val) { showHide(anniversaryLabelBox, false); showHide(anniversaryContactsBox, false); }
        });
        anniversaryRadioLabel.selectedProperty().addListener((obs, old, val) -> {
            if (val) { showHide(anniversaryLabelBox, true); showHide(anniversaryContactsBox, false); }
        });
        anniversaryRadioContacts.selectedProperty().addListener((obs, old, val) -> {
            if (val) { showHide(anniversaryLabelBox, false); showHide(anniversaryContactsBox, true); }
        });

        List<Tag> tags = tagDAO.findAll();
        anniversaryLabelCombo.getItems().addAll(tags);
        if (!tags.isEmpty()) anniversaryLabelCombo.getSelectionModel().selectFirst();

        setupContactSearch(anniversaryContactSearch, anniversarySelectedContactsFlow,
            anniversarySelectedContactIds, "anniversary");
    }

    private void setupContactSearch(TextField searchField, FlowPane selectedFlow,
                                    List<Integer> selectedIds, String type) {
        searchField.textProperty().addListener((obs, old, query) -> {
            if (query == null || query.isBlank()) return;
            List<Contact> matches = contactDAO.findAllWithTags().stream()
                .filter(c -> c.getFullName().toLowerCase().contains(query.toLowerCase()))
                .filter(c -> !selectedIds.contains(c.getId()))
                .limit(5)
                .collect(Collectors.toList());
            // Build dropdown-style suggestion below the field
            // We add chips when user clicks suggestion
            VBox parent = (VBox) searchField.getParent();
            // Remove old suggestions
            parent.getChildren().removeIf(n -> "contact-suggestion-box".equals(n.getUserData()));
            if (matches.isEmpty()) return;

            VBox suggestBox = new VBox(2);
            suggestBox.setUserData("contact-suggestion-box");
            suggestBox.setStyle("-fx-background-color: rgba(248,246,255,0.98); " +
                "-fx-border-color: rgba(124,58,237,0.25); -fx-border-radius: 8; " +
                "-fx-background-radius: 8; -fx-padding: 4;");
            for (Contact c : matches) {
                Label lbl = new Label(c.getFullName());
                lbl.getStyleClass().add("form-field");
                lbl.setMaxWidth(Double.MAX_VALUE);
                lbl.setCursor(javafx.scene.Cursor.HAND);
                lbl.setStyle("-fx-padding: 6 10 6 10; -fx-background-radius: 6; " +
                    "-fx-font-size: 12px; -fx-text-fill: #3b0764;");
                lbl.setOnMouseClicked(e -> {
                    selectedIds.add(c.getId());
                    searchField.clear();
                    parent.getChildren().removeIf(n -> "contact-suggestion-box".equals(n.getUserData()));
                    addContactChip(selectedFlow, selectedIds, c, type);
                });
                lbl.setOnMouseEntered(e -> lbl.setStyle("-fx-padding: 6 10 6 10; -fx-background-color: rgba(124,58,237,0.1); " +
                    "-fx-background-radius: 6; -fx-font-size: 12px; -fx-text-fill: #3b0764;"));
                lbl.setOnMouseExited(e -> lbl.setStyle("-fx-padding: 6 10 6 10; -fx-background-radius: 6; " +
                    "-fx-font-size: 12px; -fx-text-fill: #3b0764;"));
                suggestBox.getChildren().add(lbl);
            }
            parent.getChildren().add(suggestBox);
        });
    }

    private void addContactChip(FlowPane flow, List<Integer> selectedIds, Contact contact, String type) {
        HBox chip = new HBox(4);
        chip.setAlignment(Pos.CENTER_LEFT);
        chip.getStyleClass().add("days-chip");
        Label nameLbl = new Label(contact.getFullName());
        nameLbl.getStyleClass().add("days-chip-text");
        Button removeBtn = new Button("×");
        removeBtn.getStyleClass().add("days-chip-remove");
        removeBtn.setOnAction(e -> {
            selectedIds.remove(Integer.valueOf(contact.getId()));
            flow.getChildren().remove(chip);
        });
        chip.getChildren().addAll(nameLbl, removeBtn);
        flow.getChildren().add(chip);
    }

    private void setupAppearanceSection() {
        settingsDarkMode = PREFS.getBoolean("darkMode", false);
        if (settingsDarkMode) {
            settingsToggleThumb.setTranslateX(10);
            if (!settingsToggleTrack.getStyleClass().contains("toggle-on"))
                settingsToggleTrack.getStyleClass().add("toggle-on");
        }
    }

    private void loadSettings() {
        // Birthday
        ReminderSettings bSettings = reminderSettingsDAO.findByType("birthday");
        loadSectionSettings(bSettings,
            birthdayRadioAll, birthdayRadioLabel, birthdayRadioContacts,
            birthdayLabelCombo, birthdaySelectedContactsFlow, birthdaySelectedContactIds,
            birthdayDaysList, birthdayChipsFlow, birthdayRemindOnDay, "birthday");

        // Events
        loadEventSettings();

        // Anniversary
        ReminderSettings aSettings = reminderSettingsDAO.findByType("anniversary");
        loadSectionSettings(aSettings,
            anniversaryRadioAll, anniversaryRadioLabel, anniversaryRadioContacts,
            anniversaryLabelCombo, anniversarySelectedContactsFlow, anniversarySelectedContactIds,
            anniversaryDaysList, anniversaryChipsFlow, anniversaryRemindOnDay, "anniversary");
    }

    private void loadSectionSettings(ReminderSettings settings,
                                     RadioButton radioAll, RadioButton radioLabel,
                                     RadioButton radioContacts,
                                     ComboBox<Tag> labelCombo,
                                     FlowPane selectedContactsFlow,
                                     List<Integer> selectedContactIds,
                                     List<Integer> daysList,
                                     FlowPane chipsFlow,
                                     CheckBox remindOnDay,
                                     String type) {
        String appliesTo = settings.getAppliesTo();
        if (appliesTo == null || "all".equals(appliesTo)) {
            radioAll.setSelected(true);
        } else if (appliesTo.startsWith("label:")) {
            radioLabel.setSelected(true);
            try {
                int tagId = Integer.parseInt(appliesTo.substring("label:".length()).trim());
                for (Tag t : labelCombo.getItems()) {
                    if (t.getId() == tagId) { labelCombo.getSelectionModel().select(t); break; }
                }
            } catch (NumberFormatException ignored) {}
        } else if (appliesTo.startsWith("contacts:")) {
            radioContacts.setSelected(true);
            String idsPart = appliesTo.substring("contacts:".length());
            selectedContactIds.clear();
            selectedContactsFlow.getChildren().clear();
            for (String part : idsPart.split(",")) {
                try {
                    int cid = Integer.parseInt(part.trim());
                    Contact c = contactDAO.findById(cid);
                    if (c != null) {
                        selectedContactIds.add(cid);
                        addContactChip(selectedContactsFlow, selectedContactIds, c, type);
                    }
                } catch (NumberFormatException ignored) {}
            }
        }

        // Load days chips
        daysList.clear();
        chipsFlow.getChildren().clear();
        String daysBefore = settings.getDaysBefore();
        if (daysBefore != null && !daysBefore.isBlank()) {
            for (String part : daysBefore.split(",")) {
                try {
                    int d = Integer.parseInt(part.trim());
                    if (d > 0 && !daysList.contains(d)) {
                        daysList.add(d);
                        addDayChip(chipsFlow, daysList, d, type);
                    }
                } catch (NumberFormatException ignored) {}
            }
        }

        remindOnDay.setSelected(settings.isRemindOnDay());
    }

    @FXML
    void switchTab(MouseEvent e) {
        HBox clicked = (HBox) e.getSource();

        tabReminders.getStyleClass().remove("settings-tab-active");
        tabAppearance.getStyleClass().remove("settings-tab-active");
        tabAbout.getStyleClass().remove("settings-tab-active");
        tabData.getStyleClass().remove("settings-tab-active");

        clicked.getStyleClass().add("settings-tab-active");

        boolean showReminders  = (clicked == tabReminders);
        boolean showAppearance = (clicked == tabAppearance);
        boolean showAbout      = (clicked == tabAbout);
        boolean showData       = (clicked == tabData);

        remindersPane.setVisible(showReminders);  remindersPane.setManaged(showReminders);
        appearancePane.setVisible(showAppearance); appearancePane.setManaged(showAppearance);
        aboutPane.setVisible(showAbout);           aboutPane.setManaged(showAbout);
        dataPane.setVisible(showData);             dataPane.setManaged(showData);
    }

    private void addDayChip(FlowPane chipsFlow, List<Integer> daysList, int days, String type) {
        HBox chip = new HBox(4);
        chip.setAlignment(Pos.CENTER_LEFT);
        chip.getStyleClass().add("days-chip");
        Label dayLbl = new Label(days + " дн.");
        dayLbl.getStyleClass().add("days-chip-text");
        Button removeBtn = new Button("×");
        removeBtn.getStyleClass().add("days-chip-remove");
        removeBtn.setOnAction(e -> {
            daysList.remove(Integer.valueOf(days));
            chipsFlow.getChildren().remove(chip);
        });
        chip.getChildren().addAll(dayLbl, removeBtn);
        chipsFlow.getChildren().add(chip);
    }

    @FXML
    void onBirthdayAddDay() {
        addDayFromField(birthdayDaysField, birthdayDaysList, birthdayChipsFlow, "birthday");
    }

    @FXML
    void onBirthdaySave() {
        ReminderSettings s = buildSettings("birthday",
            birthdayRadioAll, birthdayRadioLabel, birthdayRadioContacts,
            birthdayLabelCombo, birthdaySelectedContactIds,
            birthdayDaysList, birthdayRemindOnDay);
        reminderSettingsDAO.save(s);
        showSavedFeedback(birthdaySavedLabel);
    }

    @FXML
    void onAnniversaryAddDay() {
        addDayFromField(anniversaryDaysField, anniversaryDaysList, anniversaryChipsFlow, "anniversary");
    }

    @FXML
    void onAnniversarySave() {
        ReminderSettings s = buildSettings("anniversary",
            anniversaryRadioAll, anniversaryRadioLabel, anniversaryRadioContacts,
            anniversaryLabelCombo, anniversarySelectedContactIds,
            anniversaryDaysList, anniversaryRemindOnDay);
        reminderSettingsDAO.save(s);
        showSavedFeedback(anniversarySavedLabel);
    }

    @FXML
    void onEventAddDay() {
        addDayFromField(eventDaysField, eventDaysList, eventChipsFlow, "event");
    }

    @FXML
    void onEventSave() {
        ReminderSettings s = new ReminderSettings();
        s.setType("event");
        s.setAppliesTo("all");
        String daysStr = eventDaysList.stream()
            .sorted()
            .map(String::valueOf)
            .collect(Collectors.joining(","));
        s.setDaysBefore(daysStr.isBlank() ? "1" : daysStr);
        s.setRemindOnDay(eventRemindOnDay.isSelected());
        reminderSettingsDAO.save(s);
        showSavedFeedback(eventSavedLabel);
    }

    @FXML
    void toggleSettingsTheme() {
        settingsDarkMode = !settingsDarkMode;
        PREFS.putBoolean("darkMode", settingsDarkMode);
        settingsToggleThumb.setTranslateX(settingsDarkMode ? 10 : -10);
        if (settingsDarkMode) {
            if (!settingsToggleTrack.getStyleClass().contains("toggle-on"))
                settingsToggleTrack.getStyleClass().add("toggle-on");
        } else {
            settingsToggleTrack.getStyleClass().remove("toggle-on");
        }
        if (onThemeChanged != null) onThemeChanged.run();
    }

    private void addDayFromField(TextField daysField, List<Integer> daysList,
                                 FlowPane chipsFlow, String type) {
        String text = daysField.getText().trim();
        if (text.isBlank()) return;
        int days;
        try {
            days = Integer.parseInt(text);
        } catch (NumberFormatException ex) {
            daysField.setStyle("-fx-border-color: #dc2626;");
            return;
        }
        daysField.setStyle("");
        if (days <= 0 || days > 365) return;
        if (daysList.contains(days)) return;
        if (daysList.size() >= 5) return;
        daysList.add(days);
        addDayChip(chipsFlow, daysList, days, type);
        daysField.clear();
    }

    private ReminderSettings buildSettings(String type,
                                           RadioButton radioAll, RadioButton radioLabel,
                                           RadioButton radioContacts,
                                           ComboBox<Tag> labelCombo,
                                           List<Integer> selectedContactIds,
                                           List<Integer> daysList,
                                           CheckBox remindOnDay) {
        ReminderSettings s = new ReminderSettings();
        s.setType(type);

        if (radioAll.isSelected()) {
            s.setAppliesTo("all");
        } else if (radioLabel.isSelected()) {
            Tag selected = labelCombo.getSelectionModel().getSelectedItem();
            s.setAppliesTo(selected != null ? "label:" + selected.getId() : "all");
        } else if (radioContacts.isSelected()) {
            if (selectedContactIds.isEmpty()) {
                s.setAppliesTo("all");
            } else {
                String ids = selectedContactIds.stream()
                    .map(String::valueOf)
                    .collect(Collectors.joining(","));
                s.setAppliesTo("contacts:" + ids);
            }
        }

        String daysStr = daysList.stream()
            .sorted()
            .map(String::valueOf)
            .collect(Collectors.joining(","));
        s.setDaysBefore(daysStr.isBlank() ? "7" : daysStr);
        s.setRemindOnDay(remindOnDay.isSelected());
        return s;
    }

    private void showSavedFeedback(Label label) {
        label.setText("✓ Сохранено");
        label.setVisible(true);
        // Fade after 2 seconds using a timeline-like approach
        new Thread(() -> {
            try { Thread.sleep(2000); } catch (InterruptedException ignored) {}
            javafx.application.Platform.runLater(() -> label.setText(""));
        }, "save-feedback").start();
    }

    @FXML
    void onDeleteAllContacts() {
        Alert confirm1 = new Alert(Alert.AlertType.CONFIRMATION);
        confirm1.setTitle("Удаление всех контактов");
        confirm1.setHeaderText("Удалить все контакты?");
        confirm1.setContentText(
            "Это действие удалит ВСЕ контакты, их заметки и напоминания безвозвратно.\n\nВы уверены?");
        confirm1.getButtonTypes().setAll(ButtonType.CANCEL, ButtonType.OK);
        ((Button) confirm1.getDialogPane().lookupButton(ButtonType.OK)).setText("Да, удалить");

        confirm1.showAndWait().ifPresent(btn -> {
            if (btn != ButtonType.OK) return;

            Alert confirm2 = new Alert(Alert.AlertType.CONFIRMATION);
            confirm2.setTitle("Подтвердите удаление");
            confirm2.setHeaderText("Последнее предупреждение");
            confirm2.setContentText("Все данные будут удалены без возможности восстановления. Продолжить?");
            confirm2.getButtonTypes().setAll(ButtonType.CANCEL, ButtonType.OK);
            ((Button) confirm2.getDialogPane().lookupButton(ButtonType.OK)).setText("Удалить безвозвратно");

            confirm2.showAndWait().ifPresent(btn2 -> {
                if (btn2 != ButtonType.OK) return;
                contactDAO.deleteAll();
                if (onContactsDeleted != null) onContactsDeleted.run();
            });
        });
    }

    private void showHide(Region node, boolean show) {
        node.setVisible(show);
        node.setManaged(show);
    }
}
