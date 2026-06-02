package com.linkora.controller;

import com.linkora.model.Contact;
import com.linkora.service.ImportResult;
import com.linkora.service.ImportService;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.util.List;

public class ImportController {

    @FXML private Label stepSubtitle;
    @FXML private Label stepBadge;
    @FXML private HBox progressDots;

    @FXML private ScrollPane step1Scroll;
    @FXML private VBox step1Content;

    @FXML private VBox step2Pane;
    @FXML private Button btnChooseFile;
    @FXML private Label selectedFileName;
    @FXML private VBox previewBox;
    @FXML private Label previewCount;
    @FXML private VBox previewList;

    @FXML private VBox step3Pane;
    @FXML private Label importedCount;
    @FXML private Label skippedCount;
    @FXML private ScrollPane skippedScroll;
    @FXML private VBox skippedList;

    @FXML private Button btnBack;
    @FXML private Button btnNext;

    private int currentStep = 1;
    private List<Contact> parsedContacts;
    private boolean importDone = false;

    private final ImportService importService = new ImportService();
    private Runnable onImportDone;

    public void setOnImportDone(Runnable r) { this.onImportDone = r; }

    @FXML
    public void initialize() {
        buildProgressDots();
        buildStep1();
        updateMeta();
    }

    // ── Step 1: instruction cards ─────────────────────────────────

    private void buildStep1() {
        VBox iphoneCard = buildPlatformCard("🍎  iPhone", List.of(
            "Откройте Настройки → [Ваше имя] → iCloud",
            "Убедитесь, что «Контакты» включены",
            "Перейдите на icloud.com в раздел Контакты",
            "Выделите все (⌘A / Ctrl+A) → Шестерёнка → Экспортировать vCard",
            "Сохраните файл .vcf на компьютер"
        ));

        VBox androidCard = buildPlatformCard("🤖  Android", List.of(
            "Откройте приложение «Контакты»",
            "Меню (⋮) → Управление контактами → Экспорт",
            "Выберите все контакты → Экспорт в .vcf",
            "Перенесите файл на компьютер через кабель или Google Drive"
        ));

        HBox row = new HBox(14, iphoneCard, androidCard);
        HBox.setHgrow(iphoneCard, Priority.ALWAYS);
        HBox.setHgrow(androidCard, Priority.ALWAYS);
        iphoneCard.setMaxWidth(Double.MAX_VALUE);
        androidCard.setMaxWidth(Double.MAX_VALUE);
        step1Content.getChildren().add(row);
    }

    private VBox buildPlatformCard(String title, List<String> steps) {
        VBox card = new VBox(10);
        card.getStyleClass().add("platform-card");
        card.setPadding(new Insets(14, 14, 16, 14));

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("platform-card-title");

        VBox stepsBox = new VBox(8);
        for (int i = 0; i < steps.size(); i++) {
            HBox stepRow = new HBox(10);
            stepRow.setAlignment(Pos.TOP_LEFT);

            Label num = new Label(String.valueOf(i + 1));
            num.getStyleClass().add("step-number");

            Label text = new Label(steps.get(i));
            text.getStyleClass().add("step-text");
            text.setWrapText(true);
            text.setMinWidth(0);
            HBox.setHgrow(text, Priority.ALWAYS);

            stepRow.getChildren().addAll(num, text);
            stepsBox.getChildren().add(stepRow);
        }

        card.getChildren().addAll(titleLabel, stepsBox);
        return card;
    }

    // ── Step 2: file selection ────────────────────────────────────

    @FXML
    void onChooseFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Выбрать файл контактов (vCard)");
        chooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("vCard (*.vcf)", "*.vcf")
        );
        File file = chooser.showOpenDialog(btnChooseFile.getScene().getWindow());
        if (file == null) return;

        selectedFileName.setText("📄 " + file.getName());
        selectedFileName.setVisible(true);
        selectedFileName.setManaged(true);

        try {
            parsedContacts = importService.parseVCard(file);
            int total = parsedContacts.size();

            previewCount.setText("Найдено: " + total + " " + plural(total));

            previewList.getChildren().clear();
            int shown = Math.min(5, total);
            for (int i = 0; i < shown; i++) {
                Contact c = parsedContacts.get(i);
                String detail = c.getPhone() != null ? c.getPhone()
                    : (c.getEmail() != null ? c.getEmail() : "—");
                Label row = new Label("• " + c.getFullName() + "   —   " + detail);
                row.getStyleClass().add("preview-contact-row");
                previewList.getChildren().add(row);
            }
            if (total > 5) {
                Label more = new Label("...и ещё " + (total - 5));
                more.getStyleClass().add("preview-more-label");
                previewList.getChildren().add(more);
            }

            previewBox.setVisible(true);
            previewBox.setManaged(true);
            btnNext.setDisable(total == 0);

        } catch (IOException e) {
            parsedContacts = null;
            new Alert(Alert.AlertType.ERROR,
                "Не удалось прочитать файл:\n" + e.getMessage(), ButtonType.OK
            ).showAndWait();
        }
    }

    // ── Navigation ────────────────────────────────────────────────

    @FXML
    void onNext() {
        if (currentStep == 3) { close(); return; }

        if (currentStep == 2) {
            if (parsedContacts == null || parsedContacts.isEmpty()) return;
            ImportResult result = importService.importContacts(parsedContacts);
            importDone = true;
            currentStep = 3;
            applyStep();
            showResult(result);
            return;
        }

        currentStep++;
        applyStep();
    }

    @FXML
    void onBack() {
        if (currentStep == 2) { currentStep = 1; applyStep(); }
    }

    private void applyStep() {
        step1Scroll.setVisible(currentStep == 1);
        step1Scroll.setManaged(currentStep == 1);
        step2Pane.setVisible(currentStep == 2);
        step2Pane.setManaged(currentStep == 2);
        step3Pane.setVisible(currentStep == 3);
        step3Pane.setManaged(currentStep == 3);

        buildProgressDots();
        updateMeta();
        updateButtons();
    }

    private void updateMeta() {
        String[] subtitles = {"Инструкция по экспорту", "Выбор файла", "Результат импорта"};
        stepSubtitle.setText(subtitles[currentStep - 1]);
        stepBadge.setText(currentStep + " / 3");
    }

    private void updateButtons() {
        boolean showBack = currentStep == 2;
        btnBack.setVisible(showBack);
        btnBack.setManaged(showBack);

        if (currentStep == 3) {
            btnNext.setText("Готово");
            btnNext.setDisable(false);
        } else if (currentStep == 2) {
            btnNext.setText("Импортировать");
            btnNext.setDisable(parsedContacts == null || parsedContacts.isEmpty());
        } else {
            btnNext.setText("Далее →");
            btnNext.setDisable(false);
        }
    }

    private void buildProgressDots() {
        progressDots.getChildren().clear();
        for (int i = 1; i <= 3; i++) {
            Region dot = new Region();
            if (i == currentStep) {
                dot.getStyleClass().add("progress-dot-active");
                dot.setPrefSize(24, 8); dot.setMinSize(24, 8); dot.setMaxSize(24, 8);
            } else {
                dot.getStyleClass().add("progress-dot");
                dot.setPrefSize(8, 8); dot.setMinSize(8, 8); dot.setMaxSize(8, 8);
            }
            progressDots.getChildren().add(dot);
        }
    }

    // ── Step 3: result ────────────────────────────────────────────

    private void showResult(ImportResult result) {
        importedCount.setText(String.valueOf(result.imported));
        skippedCount.setText(String.valueOf(result.skipped));

        if (!result.skippedNames.isEmpty()) {
            skippedList.getChildren().clear();
            int shown = Math.min(result.skippedNames.size(), 20);
            for (int i = 0; i < shown; i++) {
                Label l = new Label("• " + result.skippedNames.get(i));
                l.getStyleClass().add("skipped-name-label");
                skippedList.getChildren().add(l);
            }
            if (result.skippedNames.size() > 20) {
                Label more = new Label("...и ещё " + (result.skippedNames.size() - 20));
                more.getStyleClass().add("preview-more-label");
                skippedList.getChildren().add(more);
            }
            skippedScroll.setVisible(true);
            skippedScroll.setManaged(true);
        }
    }

    // ── Helpers ───────────────────────────────────────────────────

    private String plural(int n) {
        int mod10 = n % 10, mod100 = n % 100;
        if (mod100 >= 11 && mod100 <= 19) return "контактов";
        if (mod10 == 1) return "контакт";
        if (mod10 >= 2 && mod10 <= 4) return "контакта";
        return "контактов";
    }

    private void close() {
        if (importDone && onImportDone != null) onImportDone.run();
        ((Stage) btnNext.getScene().getWindow()).close();
    }
}
