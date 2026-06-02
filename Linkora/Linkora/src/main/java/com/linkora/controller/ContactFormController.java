package com.linkora.controller;

import com.linkora.dao.TagDAO;
import com.linkora.model.Contact;
import com.linkora.model.Tag;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import java.util.ArrayList;
import java.util.List;

public class ContactFormController {

    @FXML private Label formTitle;
    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;
    @FXML private TextField phoneField;
    @FXML private TextField emailField;
    @FXML private TextField companyField;
    @FXML private TextField jobTitleField;
    @FXML private DatePicker birthdayPicker;
    @FXML private DatePicker meetDatePicker;
    @FXML private TextField phone2Field;
    @FXML private TextField addressField;
    @FXML private TextField interestsField;
    @FXML private FlowPane tagsFlowPane;
    @FXML private ComboBox<Tag> addTagCombo;

    private final TagDAO tagDAO = new TagDAO();
    private List<Tag> contactTags = new ArrayList<>();
    private boolean saved = false;
    private Contact result;

    @FXML
    public void initialize() {
        addTagCombo.setConverter(new StringConverter<>() {
            public String toString(Tag t) { return t != null ? t.getName() : ""; }
            public Tag fromString(String s) { return null; }
        });
        addTagCombo.setOnAction(e -> {
            Tag selected = addTagCombo.getValue();
            if (selected != null) {
                boolean alreadyAdded = contactTags.stream()
                    .anyMatch(t -> t.getId() == selected.getId());
                if (!alreadyAdded) {
                    contactTags.add(selected);
                    refreshTagsFlow();
                }
                addTagCombo.setValue(null);
            }
        });
        refreshTagCombo();
    }

    private void refreshTagCombo() {
        addTagCombo.setItems(FXCollections.observableArrayList(tagDAO.findAll()));
    }

    public void setContact(Contact contact) {
        if (contact == null) return;
        formTitle.setText("Редактировать контакт");
        firstNameField.setText(nvl(contact.getFirstName()));
        lastNameField.setText(nvl(contact.getLastName()));
        phoneField.setText(nvl(contact.getPhone()));
        emailField.setText(nvl(contact.getEmail()));
        companyField.setText(nvl(contact.getCompany()));
        jobTitleField.setText(nvl(contact.getJobTitle()));
        birthdayPicker.setValue(contact.getBirthday());
        meetDatePicker.setValue(contact.getMeetDate());
        phone2Field.setText(nvl(contact.getPhone2()));
        addressField.setText(nvl(contact.getAddress()));
        interestsField.setText(nvl(contact.getInterests()));

        if (contact.getId() > 0) {
            contactTags = new ArrayList<>(tagDAO.findByContactId(contact.getId()));
        } else {
            contactTags = new ArrayList<>(contact.getTags());
        }
        refreshTagsFlow();
    }

    private void refreshTagsFlow() {
        tagsFlowPane.getChildren().clear();
        for (Tag tag : new ArrayList<>(contactTags)) {
            tagsFlowPane.getChildren().add(buildTagPill(tag));
        }
    }

    private HBox buildTagPill(Tag tag) {
        HBox pill = new HBox(4);
        pill.getStyleClass().add("form-tag-pill");
        pill.setAlignment(Pos.CENTER_LEFT);
        pill.setPadding(new Insets(3, 8, 3, 8));

        Region dot = new Region();
        dot.setPrefSize(7, 7);
        dot.setMinSize(7, 7);
        dot.setMaxSize(7, 7);
        dot.setStyle("-fx-background-color: " + tag.getColor() + "; -fx-background-radius: 4;");

        Label name = new Label(tag.getName());
        name.getStyleClass().add("form-tag-name");

        Button remove = new Button("×");
        remove.getStyleClass().add("tag-remove-btn");
        remove.setOnAction(e -> {
            contactTags.removeIf(t -> t.getId() == tag.getId());
            refreshTagsFlow();
        });

        pill.getChildren().addAll(dot, name, remove);
        return pill;
    }

    @FXML
    void onCreateTag() {
        Dialog<Tag> dialog = new Dialog<>();
        dialog.setTitle("Новая метка");
        dialog.setHeaderText(null);

        VBox content = new VBox(10);
        content.setPadding(new Insets(16, 16, 8, 16));

        Label nameLabel = new Label("Название");
        nameLabel.getStyleClass().add("field-label");
        TextField nameField = new TextField();
        nameField.setPromptText("Название метки");
        nameField.getStyleClass().add("form-field");

        Label colorLabel = new Label("Цвет");
        colorLabel.getStyleClass().add("field-label");
        ColorPicker colorPicker = new ColorPicker(Color.web("#7c3aed"));
        colorPicker.setMaxWidth(Double.MAX_VALUE);

        content.getChildren().addAll(nameLabel, nameField, colorLabel, colorPicker);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        Button okBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okBtn.setDisable(true);
        nameField.textProperty().addListener((obs, old, val) -> okBtn.setDisable(val.isBlank()));
        nameField.requestFocus();

        dialog.setResultConverter(btn -> {
            if (btn == ButtonType.OK && !nameField.getText().isBlank()) {
                Tag tag = new Tag();
                tag.setName(nameField.getText().trim());
                Color c = colorPicker.getValue();
                tag.setColor(String.format("#%02x%02x%02x",
                    (int)(c.getRed() * 255), (int)(c.getGreen() * 255), (int)(c.getBlue() * 255)));
                return tag;
            }
            return null;
        });

        dialog.showAndWait().ifPresent(tag -> {
            tagDAO.insert(tag);
            refreshTagCombo();
            if (contactTags.stream().noneMatch(t -> t.getId() == tag.getId())) {
                contactTags.add(tag);
                refreshTagsFlow();
            }
        });
    }

    @FXML
    void onSave() {
        if (firstNameField.getText().isBlank()) {
            showError("Поле «Имя» обязательно для заполнения.");
            firstNameField.requestFocus();
            return;
        }
        result = new Contact();
        result.setFirstName(firstNameField.getText().trim());
        result.setLastName(blank(lastNameField.getText()));
        result.setPhone(blank(phoneField.getText()));
        result.setEmail(blank(emailField.getText()));
        result.setCompany(blank(companyField.getText()));
        result.setJobTitle(blank(jobTitleField.getText()));
        result.setBirthday(birthdayPicker.getValue());
        result.setMeetDate(meetDatePicker.getValue());
        result.setPhone2(blank(phone2Field.getText()));
        result.setAddress(blank(addressField.getText()));
        result.setInterests(blank(interestsField.getText()));
        result.setTags(new ArrayList<>(contactTags));
        saved = true;
        close();
    }

    @FXML void onCancel() { close(); }

    public boolean isSaved() { return saved; }
    public Contact getContact() { return result; }

    private void close() { ((Stage) firstNameField.getScene().getWindow()).close(); }
    private String nvl(String s) { return s != null ? s : ""; }
    private String blank(String s) { return (s == null || s.isBlank()) ? null : s.trim(); }

    private void showError(String msg) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Ошибка ввода");
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}
