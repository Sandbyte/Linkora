package com.linkora.controller;

import com.linkora.dao.ContactDAO;
import com.linkora.model.Contact;
import com.linkora.model.Event;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class EventFormController {

    @FXML private Label formTitle;
    @FXML private TextField titleField;
    @FXML private TextArea descriptionArea;
    @FXML private DatePicker datePicker;
    @FXML private TextField timeField;
    @FXML private TextField locationField;
    @FXML private VBox contactSearchContainer;
    @FXML private TextField contactSearchField;
    @FXML private FlowPane selectedContactsFlow;
    @FXML private Label errorLabel;

    private final ContactDAO contactDAO = new ContactDAO();
    private final List<Contact> selectedContacts = new ArrayList<>();
    private boolean saved = false;
    private Event editingEvent;

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    @FXML
    public void initialize() {
        setupContactSearch();
    }

    public void setEvent(Event event) {
        this.editingEvent = event;
        if (event != null) {
            formTitle.setText("Редактировать событие");
            titleField.setText(nvl(event.getTitle()));
            descriptionArea.setText(nvl(event.getDescription()));
            datePicker.setValue(event.getDate());
            if (event.getTime() != null) {
                timeField.setText(event.getTime().format(TIME_FMT));
            }
            locationField.setText(nvl(event.getLocation()));
            for (Contact c : event.getContacts()) {
                selectedContacts.add(c);
                addContactChip(c);
            }
        }
    }

    private void setupContactSearch() {
        contactSearchField.textProperty().addListener((obs, old, query) -> {
            contactSearchContainer.getChildren().removeIf(n -> "suggestion-box".equals(n.getUserData()));
            if (query == null || query.isBlank()) return;

            List<Contact> matches = contactDAO.findAllWithTags().stream()
                .filter(c -> c.getFullName().toLowerCase().contains(query.toLowerCase()))
                .filter(c -> selectedContacts.stream().noneMatch(s -> s.getId() == c.getId()))
                .limit(5)
                .collect(Collectors.toList());

            if (matches.isEmpty()) return;

            VBox suggestBox = new VBox(2);
            suggestBox.setUserData("suggestion-box");
            suggestBox.setStyle("-fx-background-color: rgba(248,246,255,0.98); " +
                "-fx-border-color: rgba(124,58,237,0.25); -fx-border-radius: 8; " +
                "-fx-background-radius: 8; -fx-padding: 4;");
            for (Contact c : matches) {
                Label lbl = new Label(c.getFullName());
                lbl.setMaxWidth(Double.MAX_VALUE);
                lbl.setCursor(javafx.scene.Cursor.HAND);
                lbl.setStyle("-fx-padding: 6 10 6 10; -fx-background-radius: 6; " +
                    "-fx-font-size: 12px; -fx-text-fill: #3b0764;");
                lbl.setOnMouseClicked(e -> {
                    selectedContacts.add(c);
                    contactSearchField.clear();
                    contactSearchContainer.getChildren().removeIf(n -> "suggestion-box".equals(n.getUserData()));
                    addContactChip(c);
                });
                lbl.setOnMouseEntered(e -> lbl.setStyle(
                    "-fx-padding: 6 10 6 10; -fx-background-color: rgba(124,58,237,0.1); " +
                    "-fx-background-radius: 6; -fx-font-size: 12px; -fx-text-fill: #3b0764;"));
                lbl.setOnMouseExited(e -> lbl.setStyle(
                    "-fx-padding: 6 10 6 10; -fx-background-radius: 6; " +
                    "-fx-font-size: 12px; -fx-text-fill: #3b0764;"));
                suggestBox.getChildren().add(lbl);
            }
            contactSearchContainer.getChildren().add(suggestBox);
        });
    }

    private void addContactChip(Contact contact) {
        HBox chip = new HBox(4);
        chip.setAlignment(Pos.CENTER_LEFT);
        chip.getStyleClass().add("days-chip");

        Label nameLbl = new Label(contact.getFullName());
        nameLbl.getStyleClass().add("days-chip-text");

        Button removeBtn = new Button("×");
        removeBtn.getStyleClass().add("days-chip-remove");
        removeBtn.setOnAction(e -> {
            selectedContacts.removeIf(c -> c.getId() == contact.getId());
            selectedContactsFlow.getChildren().remove(chip);
        });

        chip.getChildren().addAll(nameLbl, removeBtn);
        selectedContactsFlow.getChildren().add(chip);
    }

    @FXML
    void onSave() {
        String title = titleField.getText().trim();
        if (title.isBlank()) {
            errorLabel.setText("Укажите название события");
            return;
        }
        if (datePicker.getValue() == null) {
            errorLabel.setText("Укажите дату события");
            return;
        }

        if (editingEvent == null) editingEvent = new Event();
        editingEvent.setTitle(title);
        editingEvent.setDescription(descriptionArea.getText().trim());
        editingEvent.setDate(datePicker.getValue());
        editingEvent.setTime(parseTime(timeField.getText().trim()));
        editingEvent.setLocation(locationField.getText().trim());
        editingEvent.setContacts(new ArrayList<>(selectedContacts));
        saved = true;
        close();
    }

    @FXML
    void onCancel() {
        close();
    }

    private LocalTime parseTime(String text) {
        if (text.isBlank()) return null;
        try {
            return LocalTime.parse(text, TIME_FMT);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private void close() {
        ((Stage) titleField.getScene().getWindow()).close();
    }

    private String nvl(String s) {
        return s != null ? s : "";
    }

    public boolean isSaved() { return saved; }
    public Event getEvent() { return editingEvent; }
}
