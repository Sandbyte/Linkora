package com.linkora.controller;

import com.linkora.MainApp;
import com.linkora.dao.ContactDAO;
import com.linkora.dao.EventDAO;
import com.linkora.dao.NoteDAO;
import com.linkora.dao.ReminderDAO;
import com.linkora.dao.TagDAO;
import com.linkora.model.Contact;
import com.linkora.model.Event;
import com.linkora.model.Note;
import com.linkora.model.Reminder;
import com.linkora.model.Tag;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.util.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.prefs.Preferences;
import java.util.stream.Collectors;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import javafx.scene.image.PixelReader;

public class MainController {

    private static final Logger log = LoggerFactory.getLogger(MainController.class);

    // Root
    @FXML private HBox rootBox;

    // Sidebar nav items
    @FXML private HBox navContacts;
    @FXML private HBox navClusters;
    @FXML private HBox navReminders;
    @FXML private HBox navStatistics;

    // Sidebar badges
    @FXML private Label contactsCountBadge;
    @FXML private Label remindersCountBadge;

    // Sidebar tags
    @FXML private VBox tagsContainer;

    // Theme toggle
    @FXML private StackPane themeToggleTrack;
    @FXML private Region toggleThumb;

    // Center column
    @FXML private Label centerTitle;
    @FXML private Button btnAddContact;
    @FXML private Button btnImport;
    @FXML private VBox contactsView;
    @FXML private Label placeholderLabel;
    @FXML private TextField searchField;
    @FXML private FlowPane filterChipsPane;
    @FXML private ListView<Contact> contactsList;

    // Cluster view
    @FXML private VBox clusterViewPane;
    @FXML private ComboBox<String> clusterCriteriaCombo;
    @FXML private Canvas clusterCanvas;

    // Statistics view
    @FXML private ScrollPane statisticsView;
    @FXML private VBox statisticsContent;

    // Events view
    @FXML private ScrollPane eventsScrollPane;
    @FXML private VBox eventsContent;
    @FXML private Button btnAddEvent;

    // Detail panel
    @FXML private VBox detailPanel;
    @FXML private VBox detailContentBox;
    @FXML private Label detailPlaceholder;
    @FXML private StackPane detailAvatarPane;
    @FXML private ImageView detailAvatarImage;
    @FXML private Label detailInitials;
    @FXML private Label detailName;
    @FXML private Label detailRole;
    @FXML private FlowPane detailTagsFlow;
    @FXML private Button btnEditContact;
    @FXML private Button btnMarkInteraction;
    @FXML private VBox detailPhoneBox;
    @FXML private Label detailPhone;
    @FXML private VBox detailEmailBox;
    @FXML private Label detailEmail;
    @FXML private VBox detailBirthdayBox;
    @FXML private Label detailBirthday;
    @FXML private VBox detailJobTitleBox;
    @FXML private Label detailJobTitle;
    @FXML private VBox detailCompanyBox;
    @FXML private Label detailCompany;
    @FXML private VBox detailPhone2Box;
    @FXML private Label detailPhone2;
    @FXML private VBox detailAddressBox;
    @FXML private Label detailAddress;
    @FXML private VBox detailMeetDateBox;
    @FXML private Label detailMeetDate;
    @FXML private VBox detailInterestsBox;
    @FXML private Label detailInterests;
    @FXML private VBox notesContainer;
    @FXML private VBox remindersContainer;

    private final ContactDAO contactDAO = new ContactDAO();
    private final TagDAO tagDAO = new TagDAO();
    private final NoteDAO noteDAO = new NoteDAO();
    private final ReminderDAO reminderDAO = new ReminderDAO();
    private final EventDAO eventDAO = new EventDAO();

    private ObservableList<Contact> allContacts = FXCollections.observableArrayList();
    private List<Tag> allTags = new ArrayList<>();
    private final Set<Integer> selectedTagIds = new HashSet<>();
    private HBox activeNavItem;
    private Contact selectedContact;
    private boolean darkMode = false;
    private static final Preferences PREFS = Preferences.userRoot().node("com/linkora");
    private boolean clusterCanvasBound = false;
    private String currentCriteria = "По меткам";

    private final Map<String, Image> avatarImageCache = new HashMap<>();
    private record ContactHitTarget(double cx, double cy, double r, Contact contact) {}
    private final List<ContactHitTarget> contactHitTargets = new ArrayList<>();
    private double clusterScale = 1.0;
    private double clusterOffsetX = 0, clusterOffsetY = 0;
    private double clusterDragStartX, clusterDragStartY;
    private boolean clusterWasDragged = false;

    private static final String[] CLUSTER_CRITERIA = {"По меткам", "По месяцу рождения", "По должности"};
    private static final Color[] CLUSTER_PALETTE = {
        Color.web("#7c3aed"), Color.web("#2563eb"), Color.web("#059669"),
        Color.web("#d97706"), Color.web("#dc2626"), Color.web("#0891b2"),
        Color.web("#9333ea"), Color.web("#65a30d"), Color.web("#c2410c"),
        Color.web("#0f766e"), Color.web("#1d4ed8"), Color.web("#b45309")
    };

    private static final String[] AVATAR_GRADIENTS = {
        "linear-gradient(from 0% 0% to 100% 100%, #ddd6fe, #c4b5fd)",
        "linear-gradient(from 0% 0% to 100% 100%, #d1fae5, #a7f3d0)",
        "linear-gradient(from 0% 0% to 100% 100%, #fce7f3, #fbcfe8)",
        "linear-gradient(from 0% 0% to 100% 100%, #dbeafe, #bfdbfe)",
        "linear-gradient(from 0% 0% to 100% 100%, #fef3c7, #fde68a)"
    };
    private static final String[] AVATAR_TEXT_COLORS = {
        "#4c1d95", "#064e3b", "#831843", "#1e3a8a", "#78350f"
    };

    @FXML
    public void initialize() {
        contactsList.setCellFactory(lv -> new ContactCell());
        contactsList.setPlaceholder(new Label("Нет контактов"));
        contactsList.getSelectionModel().selectedItemProperty()
            .addListener((obs, old, cur) -> onContactSelected(cur));

        setupContextMenu();
        searchField.textProperty().addListener((obs, old, cur) -> applyFilters());

        clusterCriteriaCombo.getItems().addAll(CLUSTER_CRITERIA);
        clusterCriteriaCombo.setValue(CLUSTER_CRITERIA[0]);
        clusterCriteriaCombo.valueProperty().addListener((obs, old, cur) -> {
            if (cur != null) { currentCriteria = cur; redrawClusters(); }
        });

        Circle clip = new Circle(32, 32, 32);
        detailAvatarImage.setClip(clip);
        detailAvatarImage.setPreserveRatio(false);
        Tooltip.install(detailAvatarPane, new Tooltip("Нажмите для изменения фото"));

        setupClusterCanvas();
        setActiveNav(navContacts);
        loadContacts();
        loadTagsSidebar();
        updateCounters();
        updateFilterChips();
        showDetailPlaceholder();

        darkMode = PREFS.getBoolean("darkMode", false);
        if (darkMode) {
            toggleThumb.setTranslateX(10);
            themeToggleTrack.getStyleClass().add("toggle-on");
        }
    }

    // ── Navigation ────────────────────────────────────────────────

    @FXML void showContacts() {
        setActiveNav(navContacts);
        centerTitle.setText("Контакты");
        setContactButtons(true);
        hideClusterView();
        detailPanel.setVisible(true);
        detailPanel.setManaged(true);
        contactsView.setVisible(true);
        contactsView.setManaged(true);
        placeholderLabel.setVisible(false);
        placeholderLabel.setManaged(false);
    }

    @FXML void showClusters() {
        setActiveNav(navClusters);
        centerTitle.setText("Кластеры");
        setContactButtons(false);
        contactsView.setVisible(false);
        contactsView.setManaged(false);
        placeholderLabel.setVisible(false);
        placeholderLabel.setManaged(false);
        statisticsView.setVisible(false);
        statisticsView.setManaged(false);
        eventsScrollPane.setVisible(false);
        eventsScrollPane.setManaged(false);
        detailPanel.setVisible(true);
        detailPanel.setManaged(true);
        showDetailPlaceholder();
        clusterViewPane.setVisible(true);
        clusterViewPane.setManaged(true);
        if (!clusterCanvasBound) {
            Platform.runLater(() -> {
                StackPane canvasPane = (StackPane) clusterCanvas.getParent();
                clusterCanvas.widthProperty().bind(canvasPane.widthProperty());
                clusterCanvas.heightProperty().bind(canvasPane.heightProperty());
                clusterCanvas.widthProperty().addListener((o, a, b) -> {
                    if (b.doubleValue() > 0) redrawClusters();
                });
                clusterCanvas.heightProperty().addListener((o, a, b) -> {
                    if (b.doubleValue() > 0) redrawClusters();
                });
                clusterCanvasBound = true;
                if (clusterCanvas.getWidth() > 0 && clusterCanvas.getHeight() > 0) {
                    redrawClusters();
                }
            });
        } else {
            Platform.runLater(this::redrawClusters);
        }
    }

    private void setupClusterCanvas() {
        clusterCanvas.setCursor(javafx.scene.Cursor.MOVE);
        clusterCanvas.setOnMousePressed(e -> {
            clusterDragStartX = e.getX() - clusterOffsetX;
            clusterDragStartY = e.getY() - clusterOffsetY;
            clusterWasDragged = false;
        });
        clusterCanvas.setOnMouseDragged(e -> {
            clusterWasDragged = true;
            clusterOffsetX = e.getX() - clusterDragStartX;
            clusterOffsetY = e.getY() - clusterDragStartY;
            redrawClusters();
        });
        clusterCanvas.setOnScroll(e -> {
            double factor = e.getDeltaY() > 0 ? 1.12 : 0.89;
            double oldScale = clusterScale;
            clusterScale = Math.max(0.15, Math.min(clusterScale * factor, 8.0));
            double mX = e.getX(), mY = e.getY();
            clusterOffsetX = mX - (mX - clusterOffsetX) * (clusterScale / oldScale);
            clusterOffsetY = mY - (mY - clusterOffsetY) * (clusterScale / oldScale);
            redrawClusters();
        });
        clusterCanvas.setOnMouseClicked(e -> {
            if (clusterWasDragged) return;
            double worldX = (e.getX() - clusterOffsetX) / clusterScale;
            double worldY = (e.getY() - clusterOffsetY) / clusterScale;
            for (ContactHitTarget hit : contactHitTargets) {
                double dx = worldX - hit.cx();
                double dy = worldY - hit.cy();
                double hitR = Math.max(hit.r(), 8);
                if (dx * dx + dy * dy <= hitR * hitR) {
                    selectContactFromCluster(hit.contact());
                    return;
                }
            }
        });
    }

    private void selectContactFromCluster(Contact contact) {
        allContacts.stream()
            .filter(c -> c.getId() == contact.getId())
            .findFirst()
            .ifPresentOrElse(this::onContactSelected, () -> onContactSelected(contact));
    }

    @FXML void showEvents() {
        setActiveNav(navReminders);
        centerTitle.setText("События");
        setContactButtons(false);
        btnAddEvent.setVisible(true);
        btnAddEvent.setManaged(true);
        contactsView.setVisible(false);
        contactsView.setManaged(false);
        hideClusterView();
        detailPanel.setVisible(false);
        detailPanel.setManaged(false);
        placeholderLabel.setVisible(false);
        placeholderLabel.setManaged(false);
        eventsScrollPane.setVisible(true);
        eventsScrollPane.setManaged(true);
        buildEventsContent();
    }

    @FXML void onAddEvent() {
        openEventForm(null);
    }

    @FXML void showStatistics() {
        setActiveNav(navStatistics);
        centerTitle.setText("Статистика");
        setContactButtons(false);
        contactsView.setVisible(false);
        contactsView.setManaged(false);
        hideClusterView();
        detailPanel.setVisible(false);
        detailPanel.setManaged(false);
        placeholderLabel.setVisible(false);
        placeholderLabel.setManaged(false);
        statisticsView.setVisible(true);
        statisticsView.setManaged(true);
        buildStatisticsContent();
    }

    private void setContactButtons(boolean visible) {
        btnAddContact.setVisible(visible);
        btnAddContact.setManaged(visible);
        btnImport.setVisible(visible);
        btnImport.setManaged(visible);
        btnAddEvent.setVisible(false);
        btnAddEvent.setManaged(false);
    }

    private void hideClusterView() {
        clusterViewPane.setVisible(false);
        clusterViewPane.setManaged(false);
        statisticsView.setVisible(false);
        statisticsView.setManaged(false);
        eventsScrollPane.setVisible(false);
        eventsScrollPane.setManaged(false);
    }

    private void showCenterPlaceholder(String text) {
        contactsView.setVisible(false);
        contactsView.setManaged(false);
        hideClusterView();
        statisticsView.setVisible(false);
        statisticsView.setManaged(false);
        detailPanel.setVisible(false);
        detailPanel.setManaged(false);
        placeholderLabel.setText(text);
        placeholderLabel.setVisible(true);
        placeholderLabel.setManaged(true);
    }

    private void setActiveNav(HBox nav) {
        if (activeNavItem != null) activeNavItem.getStyleClass().remove("nav-item-active");
        nav.getStyleClass().add("nav-item-active");
        activeNavItem = nav;
    }

    // ── Cluster view ──────────────────────────────────────────────

    private Map<String, List<Contact>> buildClusters(String criteria) {
        Map<String, List<Contact>> groups = new LinkedHashMap<>();
        switch (criteria) {
            case "По меткам" -> {
                for (Contact c : allContacts) {
                    if (c.getTags().isEmpty()) {
                        groups.computeIfAbsent("Без меток", k -> new ArrayList<>()).add(c);
                    } else {
                        for (Tag t : c.getTags()) {
                            groups.computeIfAbsent(t.getName(), k -> new ArrayList<>()).add(c);
                        }
                    }
                }
            }
            case "По месяцу рождения" -> {
                String[] months = {"Январь","Февраль","Март","Апрель","Май","Июнь",
                    "Июль","Август","Сентябрь","Октябрь","Ноябрь","Декабрь"};
                for (Contact c : allContacts) {
                    if (c.getBirthday() != null) {
                        groups.computeIfAbsent(months[c.getBirthday().getMonthValue() - 1],
                            k -> new ArrayList<>()).add(c);
                    } else {
                        groups.computeIfAbsent("Неизвестно", k -> new ArrayList<>()).add(c);
                    }
                }
            }
            case "По должности" -> {
                for (Contact c : allContacts) {
                    String key = (c.getJobTitle() != null && !c.getJobTitle().isBlank())
                        ? c.getJobTitle() : "Без должности";
                    groups.computeIfAbsent(key, k -> new ArrayList<>()).add(c);
                }
            }
        }
        return groups;
    }

    private void redrawClusters() {
        double w = clusterCanvas.getWidth();
        double h = clusterCanvas.getHeight();
        if (w <= 0 || h <= 0) return;
        GraphicsContext gc = clusterCanvas.getGraphicsContext2D();
        gc.clearRect(0, 0, w, h);
        contactHitTargets.clear();
        Map<String, List<Contact>> clusters = buildClusters(currentCriteria);
        if (clusters.isEmpty()) return;
        gc.save();
        gc.transform(clusterScale, 0, 0, clusterScale, clusterOffsetX, clusterOffsetY);
        layoutAndDrawClusters(gc, clusters, w, h);
        gc.restore();
    }

    private void layoutAndDrawClusters(GraphicsContext gc,
                                        Map<String, List<Contact>> clusters,
                                        double W, double H) {
        int n = clusters.size();
        int cols = Math.max(1, (int) Math.ceil(Math.sqrt(n * (W / H))));
        int rows = (int) Math.ceil((double) n / cols);
        double cellW = W / cols;
        double cellH = H / rows;
        double baseR = Math.min(cellW, cellH) * 0.40;
        baseR = Math.max(baseR, 65);

        int i = 0;
        int colorIdx = 0;
        for (Map.Entry<String, List<Contact>> entry : clusters.entrySet()) {
            int col = i % cols;
            int row = i / cols;
            double cx = cellW * col + cellW / 2.0;
            double cy = cellH * row + cellH / 2.0;
            int count = entry.getValue().size();
            double r = baseR * (0.75 + 0.25 * Math.min(count, 15) / 15.0);
            r = Math.max(r, 60);
            Color base = CLUSTER_PALETTE[colorIdx % CLUSTER_PALETTE.length];
            drawBubble(gc, cx, cy, r, entry.getKey(), entry.getValue(), base);
            i++;
            colorIdx++;
        }
    }

    private void drawBubble(GraphicsContext gc, double cx, double cy, double r,
                             String label, List<Contact> contacts, Color base) {
        // Outer glow
        gc.setFill(base.deriveColor(0, 1, 1, 0.07));
        gc.fillOval(cx - r - 10, cy - r - 10, (r + 10) * 2, (r + 10) * 2);

        // Main fill
        gc.setFill(base.deriveColor(0, 1, 1, 0.17));
        gc.fillOval(cx - r, cy - r, r * 2, r * 2);

        // Border
        gc.setStroke(base.deriveColor(0, 1, 1, 0.55));
        gc.setLineWidth(1.5);
        gc.strokeOval(cx - r, cy - r, r * 2, r * 2);

        // Group label
        gc.setFont(Font.font("System", FontWeight.BOLD, 13));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.CENTER);
        String displayLabel = label.length() > 20 ? label.substring(0, 18) + "…" : label;
        gc.setStroke(Color.color(0, 0, 0, 0.55));
        gc.setLineWidth(2.5);
        gc.strokeText(displayLabel, cx, cy - r + 18);
        gc.setFill(Color.WHITE.deriveColor(0, 1, 1, 0.92));
        gc.fillText(displayLabel, cx, cy - r + 18);

        // Count badge
        int count = contacts.size();
        double badgeW = count >= 10 ? 28 : 20;
        double badgeH = 16;
        gc.setFill(base.deriveColor(0, 1, 0.85, 0.75));
        gc.fillRoundRect(cx - badgeW / 2, cy - r + 26, badgeW, badgeH, 8, 8);
        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("System", FontWeight.BOLD, 10));
        gc.fillText(String.valueOf(count), cx, cy - r + 34);

        // All contacts in Vogel/sunflower spiral (fits any count)
        double availR = r * 0.78 - 6;
        double miniR = Math.max(3.5, Math.min(r * 0.17, availR / (Math.sqrt(count) * 1.4)));
        double goldenAngle = Math.PI * (3.0 - Math.sqrt(5.0));
        double spiralCy = cy + 12;
        for (int j = 0; j < count; j++) {
            double d = (count == 1) ? 0 : Math.sqrt((j + 0.5) / count) * (availR - miniR);
            double theta = j * goldenAngle;
            double mx = cx + d * Math.cos(theta);
            double my = spiralCy + d * Math.sin(theta);
            drawMiniAvatar(gc, mx, my, miniR, contacts.get(j), base);
            contactHitTargets.add(new ContactHitTarget(mx, my, Math.max(miniR, 6), contacts.get(j)));
        }
    }

    private void drawMiniAvatar(GraphicsContext gc, double cx, double cy, double r,
                                 Contact contact, Color base) {
        gc.setFill(base.deriveColor(0, 0.75, 1.35, 0.85));
        gc.fillOval(cx - r, cy - r, r * 2, r * 2);

        boolean drewPhoto = false;
        String path = contact.getAvatarPath();
        if (path != null) {
            Image img = avatarImageCache.computeIfAbsent(path, p -> {
                File f = new File(p);
                return f.exists() ? new Image(f.toURI().toString(), 128, 128, false, true) : null;
            });
            if (img != null && !img.isError()) {
                gc.save();
                gc.beginPath();
                gc.arc(cx, cy, r, r, 0, 360);
                gc.closePath();
                gc.clip();
                gc.drawImage(img, cx - r, cy - r, r * 2, r * 2);
                gc.restore();
                drewPhoto = true;
            }
        }

        if (!drewPhoto) {
            gc.setFill(Color.WHITE.deriveColor(0, 1, 1, 0.93));
            double fontSize = Math.max(r * 0.62, 6);
            gc.setFont(Font.font("System", FontWeight.BOLD, fontSize));
            gc.setTextAlign(TextAlignment.CENTER);
            gc.setTextBaseline(VPos.CENTER);
            gc.fillText(contact.getInitials(), cx, cy);
        }

        gc.setStroke(Color.WHITE.deriveColor(0, 1, 1, 0.45));
        gc.setLineWidth(0.8);
        gc.strokeOval(cx - r, cy - r, r * 2, r * 2);
    }

    // ── Photo upload ──────────────────────────────────────────────

    @FXML void onChangeAvatar() {
        if (selectedContact == null) return;
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Выбрать фото");
        chooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("Изображения", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp"));
        File file = chooser.showOpenDialog(rootBox.getScene().getWindow());
        if (file == null) return;
        Optional<File> croppedOpt = showCropDialog(file, (Stage) rootBox.getScene().getWindow());
        if (croppedOpt.isEmpty()) return;
        try {
            Path dataDir = Paths.get(System.getProperty("user.home"), ".linkora", "avatars");
            Files.createDirectories(dataDir);
            Path dest = dataDir.resolve(selectedContact.getId() + ".jpg");
            Files.copy(croppedOpt.get().toPath(), dest, StandardCopyOption.REPLACE_EXISTING);
            selectedContact.setAvatarPath(dest.toString());
            contactDAO.update(selectedContact);
            avatarImageCache.remove(dest.toString());
            showContactAvatar(selectedContact);
            loadContacts();
        } catch (IOException e) {
            log.error("Ошибка открытия формы", e);
        }
    }

    private Optional<File> showCropDialog(File originalFile, Stage owner) {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.initOwner(owner);
        stage.setTitle("Обрезка фото");
        stage.setResizable(false);

        Image origImg = new Image(originalFile.toURI().toString());
        double iw = origImg.getWidth(), ih = origImg.getHeight();
        double maxDisplay = 440;
        double dispScale = Math.min(maxDisplay / iw, maxDisplay / ih);
        double dw = iw * dispScale, dh = ih * dispScale;

        Canvas canvas = new Canvas(dw, dh);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        double[] cx = {dw / 2}, cy = {dh / 2};
        double[] cr = {Math.min(dw, dh) * 0.43};
        boolean[] resizing = {false}, moving = {false};
        double[] dragOX = {0}, dragOY = {0};

        Runnable draw = () -> {
            gc.clearRect(0, 0, dw, dh);
            gc.drawImage(origImg, 0, 0, dw, dh);
            gc.setFill(new Color(0, 0, 0, 0.55));
            gc.fillRect(0, 0, dw, dh);
            gc.save();
            gc.beginPath();
            gc.arc(cx[0], cy[0], cr[0], cr[0], 0, 360);
            gc.closePath();
            gc.clip();
            gc.drawImage(origImg, 0, 0, dw, dh);
            gc.restore();
            gc.setStroke(Color.WHITE);
            gc.setLineWidth(2);
            gc.strokeOval(cx[0] - cr[0], cy[0] - cr[0], cr[0] * 2, cr[0] * 2);
            double hx = cx[0], hy = cy[0] + cr[0];
            gc.setFill(Color.WHITE);
            gc.fillOval(hx - 7, hy - 7, 14, 14);
            gc.setStroke(Color.web("#7c3aed"));
            gc.setLineWidth(1.5);
            gc.strokeOval(hx - 7, hy - 7, 14, 14);
        };

        canvas.setOnMousePressed(e -> {
            double mx = e.getX(), my = e.getY();
            double hx = cx[0], hy = cy[0] + cr[0];
            if (Math.hypot(mx - hx, my - hy) < 14) {
                resizing[0] = true;
            } else {
                double dx = mx - cx[0], dy = my - cy[0];
                if (dx * dx + dy * dy <= cr[0] * cr[0]) {
                    moving[0] = true;
                    dragOX[0] = mx - cx[0];
                    dragOY[0] = my - cy[0];
                }
            }
        });
        canvas.setOnMouseDragged(e -> {
            double mx = e.getX(), my = e.getY();
            if (resizing[0]) {
                double newR = Math.hypot(mx - cx[0], my - cy[0]);
                cr[0] = Math.max(20, Math.min(newR, Math.min(dw, dh) * 0.49));
                draw.run();
            } else if (moving[0]) {
                cx[0] = Math.max(cr[0], Math.min(dw - cr[0], mx - dragOX[0]));
                cy[0] = Math.max(cr[0], Math.min(dh - cr[0], my - dragOY[0]));
                draw.run();
            }
        });
        canvas.setOnMouseReleased(e -> { resizing[0] = false; moving[0] = false; });

        Button okBtn = new Button("Применить");
        Button cancelBtn = new Button("Отмена");
        okBtn.getStyleClass().add("d-btn-primary");
        cancelBtn.getStyleClass().add("btn-secondary");
        HBox buttons = new HBox(10, cancelBtn, okBtn);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        buttons.setPadding(new Insets(10, 14, 12, 14));

        Label hint = new Label("Перетащите круг · Потяните нижнюю точку для изменения размера");
        hint.getStyleClass().add("field-label");
        hint.setPadding(new Insets(6, 14, 2, 14));

        VBox root = new VBox(0, canvas, hint, buttons);
        root.getStyleClass().add("form-pane");

        File[] result = {null};
        okBtn.setOnAction(e -> {
            double origCX = cx[0] / dispScale;
            double origCY = cy[0] / dispScale;
            double origCR = cr[0] / dispScale;
            int startX = (int) Math.max(0, Math.round(origCX - origCR));
            int startY = (int) Math.max(0, Math.round(origCY - origCR));
            int size = (int) Math.round(origCR * 2);
            size = Math.min(size, (int) iw - startX);
            size = Math.min(size, (int) ih - startY);
            size = Math.max(1, size);
            int outSize = Math.min(size, 512);
            PixelReader pr = origImg.getPixelReader();
            BufferedImage bimg = new BufferedImage(outSize, outSize, BufferedImage.TYPE_INT_RGB);
            double sc = (double) size / outSize;
            for (int py = 0; py < outSize; py++) {
                for (int px = 0; px < outSize; px++) {
                    int srcX = Math.min(startX + (int)(px * sc), (int) iw - 1);
                    int srcY = Math.min(startY + (int)(py * sc), (int) ih - 1);
                    bimg.setRGB(px, py, pr.getArgb(srcX, srcY) & 0xFFFFFF);
                }
            }
            try {
                File tmp = File.createTempFile("linkora_crop_", ".jpg");
                tmp.deleteOnExit();
                ImageIO.write(bimg, "jpg", tmp);
                result[0] = tmp;
            } catch (IOException ex) {
                ex.printStackTrace();
            }
            stage.close();
        });
        cancelBtn.setOnAction(e -> stage.close());

        Scene scene = new Scene(root);
        scene.getStylesheets().add(MainApp.class.getResource("css/app.css").toExternalForm());
        if (darkMode) applyDarkCss(scene);
        stage.setScene(scene);
        draw.run();
        stage.showAndWait();
        return Optional.ofNullable(result[0]);
    }

    private void showContactAvatar(Contact contact) {
        if (contact.getAvatarPath() != null) {
            File f = new File(contact.getAvatarPath());
            if (f.exists()) {
                Image img = new Image(f.toURI().toString(), 128, 128, false, true);
                detailAvatarImage.setImage(img);
                detailAvatarImage.setVisible(true);
                detailAvatarImage.setManaged(true);
                detailInitials.setVisible(false);
                detailInitials.setManaged(false);
                return;
            }
        }
        detailAvatarImage.setVisible(false);
        detailAvatarImage.setManaged(false);
        detailInitials.setVisible(true);
        detailInitials.setManaged(true);
    }

    // ── Contacts ──────────────────────────────────────────────────

    private void loadContacts() {
        allContacts = FXCollections.observableArrayList(contactDAO.findAllWithTags());
        applyFilters();
    }

    private void applyFilters() {
        String query = searchField.getText();
        Set<Integer> noteHits = (query != null && !query.isBlank())
            ? noteDAO.findContactIdsContaining(query.toLowerCase())
            : Set.of();
        List<Contact> filtered = allContacts.stream()
            .filter(c -> selectedTagIds.isEmpty() || c.getTags().stream()
                .anyMatch(t -> selectedTagIds.contains(t.getId())))
            .filter(c -> query == null || query.isBlank() || matchesSearch(c, query, noteHits))
            .collect(Collectors.toList());
        contactsList.setItems(FXCollections.observableArrayList(filtered));
        updateCounters();
    }

    private boolean matchesSearch(Contact c, String q, Set<Integer> noteHits) {
        String lq = q.toLowerCase();
        if (c.getFullName().toLowerCase().contains(lq)) return true;
        if (c.getEmail() != null && c.getEmail().toLowerCase().contains(lq)) return true;
        if (c.getPhone() != null && c.getPhone().toLowerCase().contains(lq)) return true;
        if (c.getCompany() != null && c.getCompany().toLowerCase().contains(lq)) return true;
        if (c.getJobTitle() != null && c.getJobTitle().toLowerCase().contains(lq)) return true;
        if (c.getTags().stream().anyMatch(t -> t.getName().toLowerCase().contains(lq))) return true;
        if (noteHits.contains(c.getId())) return true;
        if (c.getBirthday() != null) {
            String bNumeric = c.getBirthday().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));
            String bRussian = c.getBirthday().format(DateTimeFormatter.ofPattern("d MMMM yyyy", new Locale("ru")));
            if (bNumeric.contains(lq) || bRussian.toLowerCase().contains(lq)) return true;
        }
        return false;
    }

    private void setupContextMenu() {
        ContextMenu menu = new ContextMenu();
        MenuItem edit = new MenuItem("Редактировать");
        MenuItem delete = new MenuItem("Удалить");
        edit.setOnAction(e -> { if (selectedContact != null) openContactForm(selectedContact); });
        delete.setOnAction(e -> { if (selectedContact != null) confirmDelete(selectedContact); });
        menu.getItems().addAll(edit, new SeparatorMenuItem(), delete);
        contactsList.setContextMenu(menu);
    }

    @FXML void onAddContact() { openContactForm(null); }

    @FXML void onImportContacts() { openImportDialog(); }

    private void openImportDialog() {
        try {
            FXMLLoader loader = new FXMLLoader(MainApp.class.getResource("view/import-dialog.fxml"));
            Parent root = loader.load();
            ImportController ctrl = loader.getController();
            ctrl.setOnImportDone(() -> {
                loadContacts();
                loadTagsSidebar();
                updateCounters();
                updateFilterChips();
            });
            Stage dialog = new Stage();
            dialog.setTitle("Импорт контактов");
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.setResizable(false);
            Scene scene = new Scene(root, 660, 600);
            scene.getStylesheets().add(MainApp.class.getResource("css/app.css").toExternalForm());
            if (darkMode) applyDarkCss(scene);
            dialog.setScene(scene);
            dialog.showAndWait();
        } catch (IOException e) {
            log.error("Ошибка открытия формы", e);
        }
    }

    @FXML void onEditContact() {
        if (selectedContact != null) openContactForm(selectedContact);
    }

    @FXML void onMarkInteraction() {
        if (selectedContact == null) return;
        selectedContact.setLastInteraction(LocalDate.now());
        contactDAO.update(selectedContact);
        loadContacts();
        btnMarkInteraction.setText("Записано ✓");
        btnMarkInteraction.setDisable(true);
        PauseTransition pause = new PauseTransition(Duration.seconds(2));
        pause.setOnFinished(e -> {
            btnMarkInteraction.setText("Отметить");
            btnMarkInteraction.setDisable(false);
        });
        pause.play();
    }

    private void openContactForm(Contact contact) {
        try {
            FXMLLoader loader = new FXMLLoader(MainApp.class.getResource("view/contact-form.fxml"));
            Parent root = loader.load();
            ContactFormController ctrl = loader.getController();
            ctrl.setContact(contact);
            Stage dialog = new Stage();
            dialog.setTitle(contact == null ? "Новый контакт" : "Редактировать контакт");
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.setResizable(false);
            Scene scene = new Scene(root, 520, 720);
            scene.getStylesheets().add(MainApp.class.getResource("css/app.css").toExternalForm());
            if (darkMode) applyDarkCss(scene);
            dialog.setScene(scene);
            dialog.showAndWait();
            if (ctrl.isSaved()) {
                Contact result = ctrl.getContact();
                if (contact == null) {
                    contactDAO.insert(result);
                } else {
                    result.setId(contact.getId());
                    result.setAvatarPath(contact.getAvatarPath());
                    contactDAO.update(result);
                }
                tagDAO.setTagsForContact(result.getId(), result.getTags());
                loadContacts();
                loadTagsSidebar();
                updateCounters();
                updateFilterChips();
            }
        } catch (IOException e) {
            log.error("Ошибка открытия формы", e);
        }
    }

    private void confirmDelete(Contact contact) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Удаление контакта");
        alert.setHeaderText("Удалить «" + contact.getFullName() + "»?");
        alert.setContentText("Все заметки и напоминания контакта будут удалены.");
        Optional<ButtonType> res = alert.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.OK) {
            contactDAO.delete(contact.getId());
            showDetailPlaceholder();
            selectedContact = null;
            loadContacts();
            loadTagsSidebar();
            updateCounters();
        }
    }

    private void updateCounters() {
        contactsCountBadge.setText(String.valueOf(allContacts.size()));
        int upcoming = eventDAO.countUpcoming();
        remindersCountBadge.setText(upcoming > 0 ? String.valueOf(upcoming) : "");
        remindersCountBadge.setVisible(upcoming > 0);
        remindersCountBadge.setManaged(upcoming > 0);
    }

    // ── Detail panel ──────────────────────────────────────────────

    private void onContactSelected(Contact contact) {
        selectedContact = contact;
        if (contact == null) { showDetailPlaceholder(); return; }
        detailPlaceholder.setVisible(false);
        detailPlaceholder.setManaged(false);
        detailContentBox.setVisible(true);
        detailContentBox.setManaged(true);

        int colorIdx = Math.abs(contact.getId() % AVATAR_GRADIENTS.length);
        detailAvatarPane.setStyle("-fx-background-color: " + AVATAR_GRADIENTS[colorIdx] + ";");
        detailInitials.setStyle("-fx-text-fill: " + AVATAR_TEXT_COLORS[colorIdx] + ";");
        detailInitials.setText(contact.getInitials());
        showContactAvatar(contact);

        detailName.setText(contact.getFullName());
        String role = buildSubText(contact);
        detailRole.setText(role.isEmpty() ? "" : role);

        detailTagsFlow.getChildren().clear();
        for (Tag tag : contact.getTags()) {
            detailTagsFlow.getChildren().add(buildTagPill(tag));
        }

        boolean hasPhone = contact.getPhone() != null && !contact.getPhone().isBlank();
        detailPhoneBox.setVisible(hasPhone); detailPhoneBox.setManaged(hasPhone);
        detailPhone.setText(nvl(contact.getPhone()));

        boolean hasEmail = contact.getEmail() != null && !contact.getEmail().isBlank();
        detailEmailBox.setVisible(hasEmail); detailEmailBox.setManaged(hasEmail);
        detailEmail.setText(nvl(contact.getEmail()));

        boolean hasBirthday = contact.getBirthday() != null;
        detailBirthdayBox.setVisible(hasBirthday); detailBirthdayBox.setManaged(hasBirthday);
        detailBirthday.setText(hasBirthday
            ? contact.getBirthday().format(DateTimeFormatter.ofPattern("d MMMM yyyy", new Locale("ru"))) : "");

        boolean hasJobTitle = contact.getJobTitle() != null && !contact.getJobTitle().isBlank();
        detailJobTitleBox.setVisible(hasJobTitle); detailJobTitleBox.setManaged(hasJobTitle);
        detailJobTitle.setText(nvl(contact.getJobTitle()));

        boolean hasCompany = contact.getCompany() != null && !contact.getCompany().isBlank();
        detailCompanyBox.setVisible(hasCompany); detailCompanyBox.setManaged(hasCompany);
        detailCompany.setText(nvl(contact.getCompany()));

        boolean hasPhone2 = contact.getPhone2() != null && !contact.getPhone2().isBlank();
        detailPhone2Box.setVisible(hasPhone2); detailPhone2Box.setManaged(hasPhone2);
        detailPhone2.setText(nvl(contact.getPhone2()));

        boolean hasAddress = contact.getAddress() != null && !contact.getAddress().isBlank();
        detailAddressBox.setVisible(hasAddress); detailAddressBox.setManaged(hasAddress);
        detailAddress.setText(nvl(contact.getAddress()));

        boolean hasMeetDate = contact.getMeetDate() != null;
        detailMeetDateBox.setVisible(hasMeetDate); detailMeetDateBox.setManaged(hasMeetDate);
        detailMeetDate.setText(hasMeetDate
            ? contact.getMeetDate().format(DateTimeFormatter.ofPattern("d MMMM yyyy", new Locale("ru"))) : "");

        boolean hasInterests = contact.getInterests() != null && !contact.getInterests().isBlank();
        detailInterestsBox.setVisible(hasInterests); detailInterestsBox.setManaged(hasInterests);
        detailInterests.setText(nvl(contact.getInterests()));

        refreshNotes(contact);

        remindersContainer.getChildren().clear();
        for (Reminder reminder : reminderDAO.findByContactId(contact.getId())) {
            remindersContainer.getChildren().add(buildReminderRow(reminder));
        }
    }

    private void showDetailPlaceholder() {
        detailPlaceholder.setVisible(true);
        detailPlaceholder.setManaged(true);
        detailContentBox.setVisible(false);
        detailContentBox.setManaged(false);
    }

    // ── Notes ─────────────────────────────────────────────────────

    @FXML void onAddNote() {
        if (selectedContact == null) return;
        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle("Новая заметка");
        dialog.setHeaderText(null);
        VBox content = new VBox(8);
        content.setPadding(new Insets(14, 16, 8, 16));
        TextArea area = new TextArea();
        area.setPromptText("Текст заметки…");
        area.setWrapText(true);
        area.setPrefRowCount(4);
        area.setPrefWidth(340);
        area.getStyleClass().add("form-field");
        content.getChildren().add(area);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        Button okBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okBtn.setDisable(true);
        area.textProperty().addListener((obs, o, val) -> okBtn.setDisable(val.isBlank()));
        dialog.setResultConverter(btn -> btn == ButtonType.OK ? area.getText().trim() : null);
        dialog.showAndWait().ifPresent(text -> {
            Note note = new Note(selectedContact.getId(), null, text);
            noteDAO.insert(note);
            refreshNotes(selectedContact);
        });
    }

    private void refreshNotes(Contact contact) {
        notesContainer.getChildren().clear();
        for (Note note : noteDAO.findByContactId(contact.getId())) {
            notesContainer.getChildren().add(buildNoteBox(note));
        }
    }

    private VBox buildNoteBox(Note note) {
        VBox box = new VBox(6);
        box.getStyleClass().add("note-box");
        StackPane contentStack = new StackPane();
        VBox textContent = new VBox(4);
        if (note.getTitle() != null && !note.getTitle().isBlank()) {
            Label title = new Label(note.getTitle());
            title.getStyleClass().add("note-title");
            title.setWrapText(true);
            textContent.getChildren().add(title);
        }
        Label contentLabel = new Label(note.getContent() != null ? note.getContent() : "");
        contentLabel.getStyleClass().add("note-content");
        contentLabel.setWrapText(true);
        textContent.getChildren().add(contentLabel);
        Button deleteBtn = new Button("×");
        deleteBtn.getStyleClass().add("note-delete-btn");
        deleteBtn.setOpacity(0);
        StackPane.setAlignment(deleteBtn, Pos.TOP_RIGHT);
        deleteBtn.setOnAction(e -> {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Удаление заметки");
            confirm.setHeaderText(null);
            confirm.setContentText("Удалить эту заметку?");
            confirm.showAndWait()
                .filter(r -> r == ButtonType.OK)
                .ifPresent(r -> {
                    noteDAO.delete(note.getId());
                    if (selectedContact != null) refreshNotes(selectedContact);
                });
        });
        contentStack.getChildren().addAll(textContent, deleteBtn);
        String dateStr = note.getCreatedAt()
            .format(DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", new Locale("ru")));
        Label dateLabel = new Label(dateStr);
        dateLabel.getStyleClass().add("note-date");
        dateLabel.setMaxWidth(Double.MAX_VALUE);
        dateLabel.setAlignment(Pos.BASELINE_RIGHT);
        box.getChildren().addAll(contentStack, dateLabel);
        box.setOnMouseEntered(e -> deleteBtn.setOpacity(1));
        box.setOnMouseExited(e -> deleteBtn.setOpacity(0));
        return box;
    }

    private HBox buildReminderRow(Reminder reminder) {
        HBox row = new HBox(10);
        row.getStyleClass().add("reminder-row");
        row.setAlignment(Pos.CENTER_LEFT);
        Region dot = new Region();
        dot.getStyleClass().add("reminder-dot");
        dot.setPrefSize(7, 7);
        dot.setMinSize(7, 7);
        dot.setMaxSize(7, 7);
        Label text = new Label(reminder.getTitle());
        text.getStyleClass().add("reminder-text");
        HBox.setHgrow(text, Priority.ALWAYS);
        String dateStr = reminder.getRemindAt()
            .format(DateTimeFormatter.ofPattern("d MMM", new Locale("ru")));
        Label date = new Label(dateStr);
        date.getStyleClass().add("reminder-date");
        row.getChildren().addAll(dot, text, date);
        return row;
    }

    // ── Tags sidebar ──────────────────────────────────────────────

    private void loadTagsSidebar() {
        allTags = tagDAO.findAll();
        Map<Integer, Integer> counts = tagDAO.getContactCountsByTag();
        tagsContainer.getChildren().clear();
        for (Tag tag : allTags) {
            tagsContainer.getChildren().add(
                buildTagSidebarRow(tag, counts.getOrDefault(tag.getId(), 0)));
        }
    }

    private HBox buildTagSidebarRow(Tag tag, int count) {
        HBox row = new HBox(7);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("tag-sidebar-row");
        row.setPadding(new Insets(5, 6, 5, 10));
        row.setCursor(javafx.scene.Cursor.HAND);

        Region dot = new Region();
        dot.setPrefSize(9, 9);
        dot.setMinSize(9, 9);
        dot.setMaxSize(9, 9);
        dot.setStyle("-fx-background-color: " + tag.getColor() + "; -fx-background-radius: 5;");

        Label name = new Label(tag.getName());
        name.getStyleClass().add("tag-sidebar-name");
        name.setMinWidth(0);
        HBox.setHgrow(name, Priority.ALWAYS);

        Label countLabel = new Label(String.valueOf(count));
        countLabel.getStyleClass().add("tag-sidebar-count");

        Button editBtn = new Button("✎");
        editBtn.getStyleClass().add("tag-edit-btn");
        editBtn.setOpacity(0);
        editBtn.setOnAction(e -> { e.consume(); openRenameTagDialog(tag, dot); });

        Button deleteBtn = new Button("×");
        deleteBtn.getStyleClass().add("tag-delete-btn");
        deleteBtn.setOpacity(0);
        deleteBtn.setOnAction(e -> { e.consume(); confirmDeleteTag(tag); });

        row.getChildren().addAll(dot, name, countLabel, editBtn, deleteBtn);
        if (selectedTagIds.contains(tag.getId())) row.getStyleClass().add("tag-sidebar-row-active");
        row.setOnMouseEntered(e -> { editBtn.setOpacity(1); deleteBtn.setOpacity(1); });
        row.setOnMouseExited(e -> { editBtn.setOpacity(0); deleteBtn.setOpacity(0); });
        row.setOnMouseClicked(e -> {
            if (selectedTagIds.contains(tag.getId())) {
                selectedTagIds.remove(tag.getId());
                row.getStyleClass().remove("tag-sidebar-row-active");
            } else {
                selectedTagIds.add(tag.getId());
                row.getStyleClass().add("tag-sidebar-row-active");
            }
            updateFilterChips();
            applyFilters();
        });
        return row;
    }

    private void confirmDeleteTag(Tag tag) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Удаление метки");
        alert.setHeaderText("Удалить метку «" + tag.getName() + "»?");
        alert.setContentText("Метка будет снята со всех контактов.");
        alert.showAndWait().filter(r -> r == ButtonType.OK).ifPresent(r -> {
            selectedTagIds.remove(tag.getId());
            tagDAO.delete(tag.getId());
            loadContacts();
            loadTagsSidebar();
            updateCounters();
            updateFilterChips();
        });
    }

    private void openRenameTagDialog(Tag tag, Region dot) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Переименовать метку");
        dialog.setHeaderText(null);
        VBox content = new VBox(10);
        content.setPadding(new Insets(16, 16, 8, 16));
        Label nameLabel = new Label("Название");
        nameLabel.getStyleClass().add("field-label");
        TextField nameField = new TextField(tag.getName());
        nameField.getStyleClass().add("form-field");
        Label colorLabel = new Label("Цвет");
        colorLabel.getStyleClass().add("field-label");
        ColorPicker colorPicker = new ColorPicker(Color.web(tag.getColor()));
        colorPicker.setMaxWidth(Double.MAX_VALUE);
        content.getChildren().addAll(nameLabel, nameField, colorLabel, colorPicker);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        Button okBtn = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        okBtn.setDisable(nameField.getText().isBlank());
        nameField.textProperty().addListener((obs, old, val) -> okBtn.setDisable(val.isBlank()));
        nameField.requestFocus();
        nameField.selectAll();
        dialog.setResultConverter(btn -> {
            if (btn == ButtonType.OK && !nameField.getText().isBlank()) {
                tag.setName(nameField.getText().trim());
                Color c = colorPicker.getValue();
                tag.setColor(String.format("#%02x%02x%02x",
                    (int)(c.getRed() * 255), (int)(c.getGreen() * 255), (int)(c.getBlue() * 255)));
                tagDAO.update(tag);
                loadContacts();
                loadTagsSidebar();
                updateFilterChips();
            }
            return null;
        });
        dialog.showAndWait();
    }

    @FXML void onAddTag() {
        Dialog<Tag> dialog = new Dialog<>();
        dialog.setTitle("Новая метка");
        dialog.setHeaderText("Создать метку");
        VBox content = new VBox(8);
        content.setPadding(new Insets(10));
        TextField nameField = new TextField();
        nameField.setPromptText("Название метки");
        ColorPicker colorPicker = new ColorPicker(Color.web("#7c3aed"));
        colorPicker.setMaxWidth(Double.MAX_VALUE);
        content.getChildren().addAll(new Label("Название:"), nameField, new Label("Цвет:"), colorPicker);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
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
            loadTagsSidebar();
            updateFilterChips();
        });
    }

    // ── Filter chips ──────────────────────────────────────────────

    private void applyChipColor(Label chip, Tag tag, boolean active) {
        try {
            String hex = tag.getColor();
            int r = Integer.parseInt(hex.substring(1, 3), 16);
            int g = Integer.parseInt(hex.substring(3, 5), 16);
            int b = Integer.parseInt(hex.substring(5, 7), 16);
            if (active) {
                chip.setStyle(String.format(
                    "-fx-background-color: rgb(%d,%d,%d);" +
                    "-fx-border-color: rgb(%d,%d,%d);" +
                    "-fx-border-width: 2;" +
                    "-fx-text-fill: white;" +
                    "-fx-font-weight: bold;",
                    r, g, b, r, g, b));
            } else {
                chip.setStyle(String.format(
                    "-fx-background-color: rgba(%d,%d,%d,0.12);" +
                    "-fx-border-color: rgba(%d,%d,%d,0.35);" +
                    "-fx-border-width: 1;" +
                    "-fx-text-fill: rgb(%d,%d,%d);",
                    r, g, b, r, g, b,
                    Math.max(0, r - 40), Math.max(0, g - 40), Math.max(0, b - 40)));
            }
        } catch (Exception ignored) {}
    }

    private void updateFilterChips() {
        filterChipsPane.getChildren().clear();
        Label allChip = new Label("Все");
        allChip.getStyleClass().add("filter-chip");
        if (selectedTagIds.isEmpty()) {
            allChip.setStyle("-fx-background-color: #7c3aed; -fx-border-color: #7c3aed;" +
                             "-fx-border-width: 2; -fx-text-fill: white; -fx-font-weight: bold;");
        }
        allChip.setCursor(javafx.scene.Cursor.HAND);
        allChip.setOnMouseClicked(e -> {
            selectedTagIds.clear();
            loadTagsSidebar();
            updateFilterChips();
            applyFilters();
        });
        filterChipsPane.getChildren().add(allChip);
        for (Tag tag : allTags) {
            Label chip = new Label(tag.getName());
            chip.getStyleClass().add("filter-chip");
            boolean active = selectedTagIds.contains(tag.getId());
            if (active) chip.getStyleClass().add("filter-chip-active");
            chip.setCursor(javafx.scene.Cursor.HAND);
            applyChipColor(chip, tag, active);
            chip.setOnMouseClicked(e -> {
                if (selectedTagIds.contains(tag.getId())) {
                    selectedTagIds.remove(tag.getId());
                } else {
                    selectedTagIds.add(tag.getId());
                }
                loadTagsSidebar();
                updateFilterChips();
                applyFilters();
            });
            filterChipsPane.getChildren().add(chip);
        }
    }

    // ── Theme ─────────────────────────────────────────────────────

    @FXML void onSettings() {
        try {
            FXMLLoader loader = new FXMLLoader(MainApp.class.getResource("view/settings.fxml"));
            Parent root = loader.load();
            SettingsController ctrl = loader.getController();
            ctrl.setOnThemeChanged(this::syncThemeFromPrefs);
            ctrl.setOnContactsDeleted(() -> {
                selectedContact = null;
                showDetailPlaceholder();
                loadContacts();
                loadTagsSidebar();
                updateCounters();
                updateFilterChips();
            });
            Stage dialog = new Stage();
            dialog.setTitle("Настройки");
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.setResizable(false);
            Scene scene = new Scene(root, 700, 520);
            scene.getStylesheets().add(MainApp.class.getResource("css/app.css").toExternalForm());
            if (darkMode) applyDarkCss(scene);
            dialog.setScene(scene);
            dialog.showAndWait();
            syncThemeFromPrefs(); // apply any theme changes made in settings
        } catch (IOException e) {
            log.error("Ошибка открытия формы", e);
        }
    }

    private void syncThemeFromPrefs() {
        boolean savedDark = PREFS.getBoolean("darkMode", false);
        if (savedDark == darkMode) return;
        darkMode = savedDark;
        toggleThumb.setTranslateX(darkMode ? 10 : -10);
        if (darkMode) {
            if (!themeToggleTrack.getStyleClass().contains("toggle-on"))
                themeToggleTrack.getStyleClass().add("toggle-on");
        } else {
            themeToggleTrack.getStyleClass().remove("toggle-on");
        }
        Scene scene = rootBox.getScene();
        String darkUrl = MainApp.class.getResource("css/dark.css").toExternalForm();
        if (darkMode) {
            if (!scene.getStylesheets().contains(darkUrl)) scene.getStylesheets().add(darkUrl);
        } else {
            scene.getStylesheets().remove(darkUrl);
        }
    }

    public void selectAndShowContact(Contact contact) {
        showContacts();
        Platform.runLater(() -> {
            contactsList.getSelectionModel().select(contact);
            contactsList.scrollTo(contact);
        });
    }

    @FXML void toggleTheme() {
        darkMode = !darkMode;
        PREFS.putBoolean("darkMode", darkMode);
        toggleThumb.setTranslateX(darkMode ? 10 : -10);
        if (darkMode) {
            if (!themeToggleTrack.getStyleClass().contains("toggle-on"))
                themeToggleTrack.getStyleClass().add("toggle-on");
        } else {
            themeToggleTrack.getStyleClass().remove("toggle-on");
        }
        Scene scene = rootBox.getScene();
        String darkUrl = MainApp.class.getResource("css/dark.css").toExternalForm();
        if (darkMode) {
            if (!scene.getStylesheets().contains(darkUrl)) scene.getStylesheets().add(darkUrl);
        } else {
            scene.getStylesheets().remove(darkUrl);
        }
    }

    private void applyDarkCss(Scene scene) {
        String darkUrl = MainApp.class.getResource("css/dark.css").toExternalForm();
        if (!scene.getStylesheets().contains(darkUrl)) scene.getStylesheets().add(darkUrl);
    }

    // ── Statistics ────────────────────────────────────────────────

    private void buildStatisticsContent() {
        statisticsContent.getChildren().clear();

        int total = allContacts.size();
        long withPhone = allContacts.stream()
            .filter(c -> c.getPhone() != null && !c.getPhone().isBlank()).count();
        long withEmail = allContacts.stream()
            .filter(c -> c.getEmail() != null && !c.getEmail().isBlank()).count();
        long withPhoto = allContacts.stream()
            .filter(c -> c.getAvatarPath() != null && new File(c.getAvatarPath()).exists()).count();
        long withBirthday = allContacts.stream().filter(c -> c.getBirthday() != null).count();
        int withNotes = new NoteDAO().countContactsWithNotes();

        // ─ Overview section ─
        Label overviewHeader = buildStatSectionHeader("ОБЗОР");
        HBox row1 = buildStatRow(
            buildStatCard(String.valueOf(total),     "Всего контактов", "#7c3aed"),
            buildStatCard(String.valueOf(withPhone), "С телефоном",     "#2563eb"),
            buildStatCard(String.valueOf(withEmail), "С email",         "#059669"),
            buildStatCard(String.valueOf(withPhoto), "С фото",          "#d97706")
        );
        HBox row2 = buildStatRow(
            buildStatCard(String.valueOf(withBirthday), "Дней рождения", "#9333ea"),
            buildStatCard(String.valueOf(withNotes),    "С заметками",   "#c2410c")
        );
        statisticsContent.getChildren().addAll(overviewHeader, row1, row2);

        // ─ Neglected contacts ─
        LocalDate today = LocalDate.now();
        List<Contact> neglected = allContacts.stream()
            .filter(c -> c.getLastInteraction() != null &&
                ChronoUnit.DAYS.between(c.getLastInteraction(), today) > 60)
            .sorted(Comparator.comparing(Contact::getLastInteraction))
            .limit(10)
            .collect(Collectors.toList());
        if (!neglected.isEmpty()) {
            statisticsContent.getChildren().add(buildStatSectionHeader("ДАВНО НЕ ОБЩАЛИСЬ"));
            for (Contact c : neglected) {
                long days = ChronoUnit.DAYS.between(c.getLastInteraction(), today);
                String ago = days < 365
                    ? (days / 30) + " мес. назад"
                    : (days / 365) + " г. назад";
                statisticsContent.getChildren().add(buildInfoRow(c.getFullName(), ago));
            }
        }

        // ─ Top tags section ─
        Map<Integer, Integer> tagCounts = tagDAO.getContactCountsByTag();
        if (!allTags.isEmpty()) {
            statisticsContent.getChildren().add(buildStatSectionHeader("ТОП МЕТОК"));
            int maxCount = tagCounts.values().stream().mapToInt(Integer::intValue).max().orElse(1);
            allTags.stream()
                .filter(t -> tagCounts.containsKey(t.getId()))
                .sorted((a, b) -> tagCounts.getOrDefault(b.getId(), 0) - tagCounts.getOrDefault(a.getId(), 0))
                .limit(8)
                .forEach(tag -> statisticsContent.getChildren().add(
                    buildTagBar(tag, tagCounts.getOrDefault(tag.getId(), 0), maxCount)));
        }

        // ─ Upcoming birthdays ─
        List<Contact> upcoming = allContacts.stream()
            .filter(c -> c.getBirthday() != null)
            .filter(c -> {
                LocalDate next = c.getBirthday().withYear(today.getYear());
                if (next.isBefore(today)) next = next.plusYears(1);
                return ChronoUnit.DAYS.between(today, next) <= 30;
            })
            .sorted(Comparator.comparingLong(c -> {
                LocalDate next = c.getBirthday().withYear(today.getYear());
                if (next.isBefore(today)) next = next.plusYears(1);
                return ChronoUnit.DAYS.between(today, next);
            }))
            .collect(Collectors.toList());
        if (!upcoming.isEmpty()) {
            statisticsContent.getChildren().add(buildStatSectionHeader("ДНИ РОЖДЕНИЯ — ближайшие 30 дней"));
            for (Contact c : upcoming) {
                LocalDate next = c.getBirthday().withYear(today.getYear());
                if (next.isBefore(today)) next = next.plusYears(1);
                long days = ChronoUnit.DAYS.between(today, next);
                String dateStr = next.format(DateTimeFormatter.ofPattern("d MMMM", new Locale("ru")));
                String daysStr = days == 0 ? "сегодня" : days == 1 ? "завтра" : "через " + days + " дн.";
                statisticsContent.getChildren().add(buildInfoRow(c.getFullName(), dateStr + " · " + daysStr));
            }
        }

        // ─ Recent interactions ─
        List<Contact> recent = allContacts.stream()
            .filter(c -> c.getLastInteraction() != null)
            .sorted(Comparator.comparing(Contact::getLastInteraction).reversed())
            .limit(8)
            .collect(Collectors.toList());
        if (!recent.isEmpty()) {
            statisticsContent.getChildren().add(buildStatSectionHeader("ПОСЛЕДНИЕ ВЗАИМОДЕЙСТВИЯ"));
            for (Contact c : recent) {
                statisticsContent.getChildren().add(
                    buildInfoRow(c.getFullName(), formatLastInteraction(c.getLastInteraction())));
            }
        }
    }

    private Label buildStatSectionHeader(String text) {
        Label lbl = new Label(text);
        lbl.getStyleClass().add("detail-section-label");
        lbl.setPadding(new Insets(8, 0, 4, 0));
        lbl.setMaxWidth(Double.MAX_VALUE);
        return lbl;
    }

    private HBox buildStatRow(VBox... cards) {
        HBox row = new HBox(10);
        for (VBox card : cards) {
            HBox.setHgrow(card, Priority.ALWAYS);
            row.getChildren().add(card);
        }
        return row;
    }

    private VBox buildStatCard(String value, String label, String color) {
        VBox card = new VBox(6);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(18, 12, 18, 12));
        card.getStyleClass().add("stat-card");

        Label valLbl = new Label(value);
        valLbl.getStyleClass().add("stat-card-value");
        valLbl.setStyle("-fx-text-fill: " + color + ";");

        Label nameLbl = new Label(label);
        nameLbl.getStyleClass().add("stat-card-label");
        nameLbl.setWrapText(true);
        nameLbl.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        nameLbl.setAlignment(Pos.CENTER);
        nameLbl.setMaxWidth(Double.MAX_VALUE);

        card.getChildren().addAll(valLbl, nameLbl);
        return card;
    }

    private HBox buildTagBar(Tag tag, int count, int maxCount) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(4, 0, 4, 0));

        Label nameLbl = new Label(tag.getName());
        nameLbl.getStyleClass().add("nav-item-text");
        nameLbl.setMinWidth(100);
        nameLbl.setMaxWidth(100);

        Region bar = new Region();
        double pct = maxCount > 0 ? (double) count / maxCount : 0;
        bar.setPrefHeight(12);
        bar.setMinHeight(12);
        bar.setMaxHeight(12);
        bar.setPrefWidth(pct * 200);
        bar.setMinWidth(4);
        bar.setStyle("-fx-background-color: " + tag.getColor() + "; -fx-background-radius: 6;");
        HBox.setHgrow(bar, Priority.NEVER);

        Label countLbl = new Label(String.valueOf(count));
        countLbl.getStyleClass().add("nav-count");

        row.getChildren().addAll(nameLbl, bar, countLbl);
        return row;
    }

    private HBox buildInfoRow(String name, String detail) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(5, 8, 5, 8));
        row.getStyleClass().add("reminder-row");

        Label nameLbl = new Label(name);
        nameLbl.getStyleClass().add("detail-field-value");
        HBox.setHgrow(nameLbl, Priority.ALWAYS);

        Label detailLbl = new Label(detail);
        detailLbl.getStyleClass().add("reminder-date");

        row.getChildren().addAll(nameLbl, detailLbl);
        return row;
    }

    // ── Events ────────────────────────────────────────────────────

    private void buildEventsContent() {
        eventsContent.getChildren().clear();

        List<Event> events = eventDAO.findAll();
        LocalDate today = LocalDate.now();

        List<Event> upcoming = events.stream()
            .filter(e -> e.getDate() != null && !e.getDate().isBefore(today))
            .collect(Collectors.toList());
        List<Event> past = events.stream()
            .filter(e -> e.getDate() != null && e.getDate().isBefore(today))
            .collect(Collectors.toList());

        if (events.isEmpty()) {
            Label empty = new Label("Нет событий. Нажмите «＋ Событие» чтобы создать первое.");
            empty.getStyleClass().add("placeholder-label");
            empty.setWrapText(true);
            empty.setMaxWidth(Double.MAX_VALUE);
            eventsContent.getChildren().add(empty);
            return;
        }

        if (!upcoming.isEmpty()) {
            eventsContent.getChildren().add(buildStatSectionHeader("ПРЕДСТОЯЩИЕ"));
            for (Event ev : upcoming) eventsContent.getChildren().add(buildEventCard(ev));
        }
        if (!past.isEmpty()) {
            eventsContent.getChildren().add(buildStatSectionHeader("ПРОШЕДШИЕ"));
            for (Event ev : past) eventsContent.getChildren().add(buildEventCard(ev));
        }
    }

    private VBox buildEventCard(Event event) {
        VBox card = new VBox(8);
        card.setPadding(new Insets(14, 16, 14, 16));
        card.getStyleClass().add("stat-card");

        String titleColor  = darkMode ? "#e9d5ff" : "#4c1d95";
        String accentColor = darkMode ? "#a78bfa" : "#7c3aed";
        String metaColor   = darkMode ? "#9580c8" : "#6b7280";

        // Title row + action buttons
        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        Label titleLbl = new Label(event.getTitle());
        titleLbl.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: " + titleColor + ";");
        titleLbl.setWrapText(true);
        HBox.setHgrow(titleLbl, Priority.ALWAYS);
        Button editBtn = new Button("Изменить");
        editBtn.getStyleClass().add("d-btn");
        Button deleteBtn = new Button("Удалить");
        deleteBtn.getStyleClass().add("d-btn");
        header.getChildren().addAll(titleLbl, editBtn, deleteBtn);
        card.getChildren().add(header);

        // Date & time
        if (event.getDate() != null) {
            String dateStr = event.getDate()
                .format(DateTimeFormatter.ofPattern("d MMMM yyyy, EEEE", new Locale("ru")));
            String timeStr = event.getTime() != null
                ? "  ·  " + event.getTime().format(DateTimeFormatter.ofPattern("HH:mm")) : "";
            Label dateLbl = new Label(dateStr + timeStr);
            dateLbl.setStyle("-fx-font-size: 12px; -fx-text-fill: " + accentColor + ";");
            card.getChildren().add(dateLbl);
        }

        // Location
        if (event.getLocation() != null && !event.getLocation().isBlank()) {
            Label locLbl = new Label("📍  " + event.getLocation());
            locLbl.setStyle("-fx-font-size: 12px; -fx-text-fill: " + metaColor + ";");
            card.getChildren().add(locLbl);
        }

        // Description
        if (event.getDescription() != null && !event.getDescription().isBlank()) {
            Label descLbl = new Label(event.getDescription());
            descLbl.setStyle("-fx-font-size: 12px; -fx-text-fill: " + metaColor + ";");
            descLbl.setWrapText(true);
            card.getChildren().add(descLbl);
        }

        // Participants
        if (!event.getContacts().isEmpty()) {
            String participants = event.getContacts().stream()
                .map(Contact::getFullName).collect(Collectors.joining(", "));
            Label partLbl = new Label("👥  " + participants);
            partLbl.setStyle("-fx-font-size: 12px; -fx-text-fill: " + metaColor + ";");
            partLbl.setWrapText(true);
            card.getChildren().add(partLbl);
        }

        editBtn.setOnAction(e -> openEventForm(event));
        deleteBtn.setOnAction(e -> confirmDeleteEvent(event));

        return card;
    }

    private void openEventForm(Event event) {
        try {
            FXMLLoader loader = new FXMLLoader(MainApp.class.getResource("view/event-form.fxml"));
            Parent root = loader.load();
            EventFormController ctrl = loader.getController();
            ctrl.setEvent(event);
            Stage dialog = new Stage();
            dialog.setTitle(event == null ? "Новое событие" : "Редактировать событие");
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.setResizable(false);
            Scene scene = new Scene(root, 500, 620);
            scene.getStylesheets().add(MainApp.class.getResource("css/app.css").toExternalForm());
            if (darkMode) applyDarkCss(scene);
            dialog.setScene(scene);
            dialog.showAndWait();
            if (ctrl.isSaved()) {
                Event result = ctrl.getEvent();
                if (event == null) {
                    eventDAO.insert(result);
                } else {
                    result.setId(event.getId());
                    eventDAO.update(result);
                }
                updateCounters();
                buildEventsContent();
            }
        } catch (IOException e) {
            log.error("Ошибка открытия формы", e);
        }
    }

    private void confirmDeleteEvent(Event event) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Удаление события");
        alert.setHeaderText("Удалить «" + event.getTitle() + "»?");
        alert.setContentText("Событие будет удалено безвозвратно.");
        Optional<ButtonType> res = alert.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.OK) {
            eventDAO.delete(event.getId());
            updateCounters();
            buildEventsContent();
        }
    }

    // ── Helpers ───────────────────────────────────────────────────

    private String buildSubText(Contact c) {
        StringBuilder sb = new StringBuilder();
        if (c.getJobTitle() != null && !c.getJobTitle().isBlank()) sb.append(c.getJobTitle());
        if (c.getCompany() != null && !c.getCompany().isBlank()) {
            if (!sb.isEmpty()) sb.append(" · ");
            sb.append(c.getCompany());
        }
        return sb.toString();
    }

    private String formatLastInteraction(LocalDate date) {
        if (date == null) return "";
        long days = ChronoUnit.DAYS.between(date, LocalDate.now());
        if (days == 0) return "сегодня";
        if (days == 1) return "вчера";
        if (days < 7) return days + " д.";
        if (days < 30) return (days / 7) + " нед.";
        if (days < 365) return (days / 30) + " мес.";
        return (days / 365) + " г.";
    }

    static Label buildTagPill(Tag tag) {
        Label pill = new Label(tag.getName());
        pill.getStyleClass().add("tag-pill");
        try {
            String hex = tag.getColor();
            int r = Integer.parseInt(hex.substring(1, 3), 16);
            int g = Integer.parseInt(hex.substring(3, 5), 16);
            int b = Integer.parseInt(hex.substring(5, 7), 16);
            int br = (int)(0.88 * 255 + 0.12 * r);
            int bg2 = (int)(0.88 * 255 + 0.12 * g);
            int bb = (int)(0.88 * 255 + 0.12 * b);
            int tr = (int)(r * 0.55);
            int tg = (int)(g * 0.55);
            int tb = (int)(b * 0.55);
            pill.setStyle(String.format(
                "-fx-background-color: rgb(%d,%d,%d); -fx-text-fill: rgb(%d,%d,%d);",
                br, bg2, bb, tr, tg, tb));
        } catch (Exception ignored) {}
        return pill;
    }

    private String nvl(String s) { return s != null ? s : ""; }

    // ── Custom list cell ──────────────────────────────────────────

    private class ContactCell extends ListCell<Contact> {

        private final HBox card = new HBox(12);
        private final StackPane avatarPane = new StackPane();
        private final ImageView photoView = new ImageView();
        private final Label initialsLabel = new Label();
        private final VBox infoBox = new VBox(2);
        private final HBox nameRow = new HBox();
        private final Label nameLabel = new Label();
        private final Label timeLabel = new Label();
        private final Label subLabel = new Label();
        private final FlowPane tagsPane = new FlowPane(4, 3);

        ContactCell() {
            avatarPane.setPrefSize(36, 36);
            avatarPane.setMinSize(36, 36);
            avatarPane.setMaxSize(36, 36);
            avatarPane.getStyleClass().add("card-avatar");

            photoView.setFitWidth(36);
            photoView.setFitHeight(36);
            photoView.setPreserveRatio(false);
            Circle clip = new Circle(18, 18, 18);
            photoView.setClip(clip);
            photoView.setVisible(false);

            initialsLabel.getStyleClass().add("card-initials");
            avatarPane.getChildren().addAll(photoView, initialsLabel);

            nameLabel.getStyleClass().add("card-name");
            nameLabel.setMinWidth(0);
            nameLabel.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(nameLabel, Priority.ALWAYS);
            timeLabel.getStyleClass().add("card-time");
            timeLabel.setMinWidth(Region.USE_PREF_SIZE);
            nameRow.getChildren().addAll(nameLabel, timeLabel);
            nameRow.setAlignment(Pos.CENTER_LEFT);
            nameRow.setSpacing(6);

            subLabel.getStyleClass().add("card-sub");
            subLabel.setMinWidth(0);
            subLabel.setMaxWidth(Double.MAX_VALUE);

            HBox.setHgrow(infoBox, Priority.ALWAYS);
            infoBox.getChildren().addAll(nameRow, subLabel, tagsPane);

            card.getStyleClass().add("contact-card");
            card.setAlignment(Pos.CENTER_LEFT);
            card.setPadding(new Insets(10, 12, 10, 12));
            card.getChildren().addAll(avatarPane, infoBox);

            getStyleClass().add("contact-cell");
            setPadding(new Insets(3, 8, 3, 8));
        }

        @Override
        public void updateSelected(boolean selected) {
            super.updateSelected(selected);
            if (selected) {
                if (!card.getStyleClass().contains("card-selected"))
                    card.getStyleClass().add("card-selected");
            } else {
                card.getStyleClass().remove("card-selected");
            }
        }

        @Override
        protected void updateItem(Contact contact, boolean empty) {
            super.updateItem(contact, empty);
            if (empty || contact == null) { setGraphic(null); return; }

            int idx = Math.abs(contact.getId() % AVATAR_GRADIENTS.length);
            avatarPane.setStyle("-fx-background-color: " + AVATAR_GRADIENTS[idx] +
                "; -fx-background-radius: 18;");

            if (contact.getAvatarPath() != null) {
                File f = new File(contact.getAvatarPath());
                if (f.exists()) {
                    photoView.setImage(new Image(f.toURI().toString(), 72, 72, false, true));
                    photoView.setVisible(true);
                    initialsLabel.setVisible(false);
                } else {
                    photoView.setVisible(false);
                    initialsLabel.setVisible(true);
                    initialsLabel.setStyle("-fx-text-fill: " + AVATAR_TEXT_COLORS[idx] + ";");
                    initialsLabel.setText(contact.getInitials());
                }
            } else {
                photoView.setVisible(false);
                initialsLabel.setVisible(true);
                initialsLabel.setStyle("-fx-text-fill: " + AVATAR_TEXT_COLORS[idx] + ";");
                initialsLabel.setText(contact.getInitials());
            }

            nameLabel.setText(contact.getFullName());
            timeLabel.setText(formatLastInteraction(contact.getLastInteraction()));

            String sub = buildSubText(contact);
            subLabel.setText(sub);
            subLabel.setVisible(!sub.isEmpty());
            subLabel.setManaged(!sub.isEmpty());

            tagsPane.getChildren().clear();
            for (Tag tag : contact.getTags()) {
                tagsPane.getChildren().add(buildTagPill(tag));
            }
            tagsPane.setVisible(!contact.getTags().isEmpty());
            tagsPane.setManaged(!contact.getTags().isEmpty());

            updateSelected(isSelected());
            setGraphic(card);
        }
    }
}
