package com.linkora;

import com.linkora.controller.MainController;
import com.linkora.controller.NotificationController;
import com.linkora.dao.DatabaseManager;
import com.linkora.model.ReminderNotification;
import com.linkora.service.SmartReminderService;
import javafx.animation.TranslateTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.geometry.Rectangle2D;
import javafx.util.Duration;

import java.awt.AWTException;
import java.awt.MenuItem;
import java.awt.PopupMenu;
import java.awt.SystemTray;
import java.awt.Toolkit;
import java.awt.TrayIcon;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;
import java.util.prefs.Preferences;

public class MainApp extends Application {

    private static final Logger log = LoggerFactory.getLogger(MainApp.class);

    private SmartReminderService reminderService;

    @Override
    public void init() {
        DatabaseManager.getInstance();
    }

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(MainApp.class.getResource("view/main-view.fxml"));
        Parent root = loader.load();
        MainController mainController = loader.getController();

        Scene scene = new Scene(root, 1200, 800);
        scene.getStylesheets().add(
            MainApp.class.getResource("css/app.css").toExternalForm()
        );

        // Apply dark mode if saved
        if (Preferences.userRoot().node("com/linkora").getBoolean("darkMode", false)) {
            scene.getStylesheets().add(
                MainApp.class.getResource("css/dark.css").toExternalForm()
            );
        }

        stage.setTitle("Linkora — Менеджер контактов");
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.setScene(scene);
        stage.show();

        setupSystemTray(stage);
        initReminderService(stage, mainController);
    }

    private void setupSystemTray(Stage stage) {
        if (!SystemTray.isSupported()) return;
        Platform.setImplicitExit(false);
        stage.setOnCloseRequest(e -> { e.consume(); stage.hide(); });

        java.awt.Image img = Toolkit.getDefaultToolkit()
            .getImage(MainApp.class.getResource("img/linkora_logo.png"));

        TrayIcon trayIcon = new TrayIcon(img, "Linkora");
        trayIcon.setImageAutoSize(true);
        trayIcon.addActionListener(e -> Platform.runLater(stage::show));

        PopupMenu menu = new PopupMenu();
        MenuItem openItem = new MenuItem("Открыть Linkora");
        openItem.addActionListener(e -> Platform.runLater(() -> {
            stage.show();
            stage.toFront();
        }));
        MenuItem exitItem = new MenuItem("Выйти");
        exitItem.addActionListener(e -> {
            Platform.exit();
            System.exit(0);
        });
        menu.add(openItem);
        menu.addSeparator();
        menu.add(exitItem);
        trayIcon.setPopupMenu(menu);

        try {
            SystemTray.getSystemTray().add(trayIcon);
        } catch (AWTException e) {
            log.error("Ошибка", e);
        }
    }

    private void initReminderService(Stage stage, MainController ctrl) {
        reminderService = new SmartReminderService();
        reminderService.start(notifs -> showNotificationPopup(stage, notifs, ctrl));
    }

    private void showNotificationPopup(Stage owner, List<ReminderNotification> notifs,
                                       MainController ctrl) {
        try {
            FXMLLoader loader = new FXMLLoader(
                MainApp.class.getResource("view/notification-popup.fxml"));
            Parent root = loader.load();
            NotificationController nc = loader.getController();

            Stage popup = new Stage();
            popup.initOwner(owner);
            popup.initModality(Modality.NONE);
            popup.initStyle(StageStyle.UNDECORATED);

            nc.setStage(popup);
            nc.setOnContactOpen(c -> {
                popup.close();
                ctrl.selectAndShowContact(c);
            });
            nc.setNotifications(notifs);

            Scene scene = new Scene(root);
            scene.getStylesheets().add(
                MainApp.class.getResource("css/app.css").toExternalForm());
            if (Preferences.userRoot().node("com/linkora").getBoolean("darkMode", false)) {
                scene.getStylesheets().add(
                    MainApp.class.getResource("css/dark.css").toExternalForm());
            }
            // Make scene background transparent so border-radius shows
            scene.setFill(null);
            popup.setScene(scene);

            // Position top-right
            Rectangle2D screen = Screen.getPrimary().getVisualBounds();
            popup.show();
            popup.setX(screen.getMaxX() - popup.getWidth() - 20);
            popup.setY(screen.getMinY() + 20);

            // Slide-in animation from the right
            TranslateTransition tt = new TranslateTransition(Duration.millis(280), root);
            tt.setFromX(popup.getWidth() + 20);
            tt.setToX(0);
            tt.play();

        } catch (Exception e) {
            log.error("Ошибка", e);
        }
    }

    @Override
    public void stop() {
        if (reminderService != null) reminderService.stop();
        DatabaseManager.getInstance().close();
    }

    public static void main(String[] args) {
        launch();
    }
}
