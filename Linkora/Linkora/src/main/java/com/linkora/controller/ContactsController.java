package com.linkora.controller;

import com.linkora.MainApp;
import com.linkora.dao.ContactDAO;
import com.linkora.model.Contact;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.io.IOException;
import java.util.Optional;

/**
 * Legacy controller — kept compilable but replaced by MainController in the new 3-column layout.
 */
public class ContactsController {

    @FXML private ListView<Contact> contactsList;

    private final ContactDAO contactDAO = new ContactDAO();
    private ObservableList<Contact> allContacts;

    @FXML
    public void initialize() {
        contactsList.setCellFactory(lv -> new ContactListCell());
        contactsList.setPlaceholder(new Label("Нет контактов. Нажмите «Добавить контакт»."));
        contactsList.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                Contact c = contactsList.getSelectionModel().getSelectedItem();
                if (c != null) openForm(c);
            }
        });

        setupContextMenu();
        loadContacts();
    }

    private void setupContextMenu() {
        ContextMenu menu = new ContextMenu();
        MenuItem edit = new MenuItem("Редактировать");
        MenuItem delete = new MenuItem("Удалить");
        edit.setOnAction(e -> {
            Contact c = contactsList.getSelectionModel().getSelectedItem();
            if (c != null) openForm(c);
        });
        delete.setOnAction(e -> {
            Contact c = contactsList.getSelectionModel().getSelectedItem();
            if (c != null) confirmDelete(c);
        });
        menu.getItems().addAll(edit, new SeparatorMenuItem(), delete);
        contactsList.setContextMenu(menu);
    }

    private void loadContacts() {
        allContacts = FXCollections.observableArrayList(contactDAO.findAll());
        contactsList.setItems(allContacts);
    }

    public void search(String query) {
        if (query == null || query.isBlank()) {
            contactsList.setItems(allContacts);
        } else {
            contactsList.setItems(
                FXCollections.observableArrayList(contactDAO.search(query.trim())));
        }
    }

    public void showAddDialog() {
        openForm(null);
    }

    private void openForm(Contact contact) {
        try {
            FXMLLoader loader = new FXMLLoader(MainApp.class.getResource("view/contact-form.fxml"));
            Parent root = loader.load();
            ContactFormController ctrl = loader.getController();
            ctrl.setContact(contact);

            Stage dialog = new Stage();
            dialog.setTitle(contact == null ? "Новый контакт" : "Редактировать контакт");
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.setResizable(false);
            Scene scene = new Scene(root, 500, 640);
            scene.getStylesheets().add(MainApp.class.getResource("css/app.css").toExternalForm());
            dialog.setScene(scene);
            dialog.showAndWait();

            if (ctrl.isSaved()) {
                Contact result = ctrl.getContact();
                if (contact == null) {
                    contactDAO.insert(result);
                } else {
                    result.setId(contact.getId());
                    contactDAO.update(result);
                }
                loadContacts();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void confirmDelete(Contact contact) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Удаление контакта");
        alert.setHeaderText("Удалить «" + contact.getFullName() + "»?");
        alert.setContentText("Все заметки и напоминания контакта будут удалены.");
        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            contactDAO.delete(contact.getId());
            loadContacts();
        }
    }

    private static class ContactListCell extends ListCell<Contact> {

        private final HBox card = new HBox(14);
        private final StackPane avatarPane = new StackPane();
        private final Label avatarLabel = new Label();
        private final VBox textBox = new VBox(3);
        private final Label nameLabel = new Label();
        private final Label detailLabel = new Label();

        ContactListCell() {
            avatarPane.getStyleClass().add("avatar-circle");
            avatarLabel.getStyleClass().add("avatar-initials");
            avatarPane.getChildren().add(avatarLabel);

            nameLabel.getStyleClass().add("contact-name");
            detailLabel.getStyleClass().add("contact-details");
            textBox.getChildren().addAll(nameLabel, detailLabel);
            HBox.setHgrow(textBox, Priority.ALWAYS);

            card.getStyleClass().add("contact-card");
            card.setAlignment(Pos.CENTER_LEFT);
            card.setMaxWidth(Double.MAX_VALUE);
            card.setPadding(new Insets(12, 16, 12, 16));
            card.getChildren().addAll(avatarPane, textBox);

            getStyleClass().add("contact-cell");
            setPadding(new Insets(4, 0, 4, 0));
        }

        @Override
        protected void updateItem(Contact contact, boolean empty) {
            super.updateItem(contact, empty);
            if (empty || contact == null) {
                setGraphic(null);
                return;
            }
            avatarLabel.setText(contact.getInitials());
            nameLabel.setText(contact.getFullName());
            String sub = contact.getCompany() != null ? contact.getCompany() : "";
            detailLabel.setText(sub);
            setGraphic(card);
        }
    }
}
