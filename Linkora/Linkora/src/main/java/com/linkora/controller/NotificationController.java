package com.linkora.controller;

import com.linkora.model.Contact;
import com.linkora.model.ReminderNotification;
import javafx.animation.FadeTransition;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.List;
import java.util.function.Consumer;

public class NotificationController {

    @FXML private VBox notificationsContainer;

    private Stage stage;
    private Consumer<Contact> onContactOpen;

    public void setStage(Stage s) {
        this.stage = s;
    }

    public void setOnContactOpen(Consumer<Contact> c) {
        this.onContactOpen = c;
    }

    public void setNotifications(List<ReminderNotification> notifs) {
        notificationsContainer.getChildren().clear();
        for (ReminderNotification n : notifs) {
            notificationsContainer.getChildren().add(buildRow(n));
        }
    }

    private HBox buildRow(ReminderNotification n) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("notif-item");

        Label iconLbl = new Label(n.getIcon());
        iconLbl.getStyleClass().add("notif-icon");

        Label msgLbl = new Label(n.getMessage());
        msgLbl.getStyleClass().add("notif-message");
        msgLbl.setWrapText(true);
        HBox.setHgrow(msgLbl, Priority.ALWAYS);

        Button openBtn = new Button("Открыть");
        openBtn.getStyleClass().add("btn-settings-save");
        openBtn.setOnAction(e -> {
            if (onContactOpen != null) onContactOpen.accept(n.getContact());
        });

        row.getChildren().addAll(iconLbl, msgLbl, openBtn);
        return row;
    }

    @FXML
    void onClose() {
        if (stage == null) return;
        FadeTransition ft = new FadeTransition(Duration.millis(200), stage.getScene().getRoot());
        ft.setFromValue(1.0);
        ft.setToValue(0.0);
        ft.setOnFinished(e -> stage.close());
        ft.play();
    }
}
