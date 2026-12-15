package cm.odigital.dexterwhatsapp;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.prefs.Preferences;

/** Coordinates the account list and the independently stored WebView profiles. */
public final class DexterController {
    private static final String WHATSAPP_URL = "https://web.whatsapp.com/";

    private final Path dataDirectory;
    private final Preferences preferences = Preferences.userNodeForPackage(DexterController.class);
    private final List<Session> sessions = new ArrayList<>();
    private final ListView<Session> sessionList = new ListView<>(FXCollections.observableArrayList());
    private final StackPane browserArea = new StackPane();
    private final Label pageTitle = new Label("Welcome to Dexter");
    private final Label pageSubtitle = new Label("Choose an account or add a WhatsApp session to get started.");
    private final Button backButton = new Button("‹");
    private final Button forwardButton = new Button("›");
    private final Button reloadButton = new Button("↻");
    private final Label connectionStatus = new Label("No session selected");
    private Session activeSession;

    public DexterController(Path dataDirectory) {
        this.dataDirectory = dataDirectory;
    }

    public Node createView() {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("app-root");
        root.setLeft(createSidebar());
        root.setCenter(createWorkspace());
        return root;
    }

    private Node createSidebar() {
        VBox sidebar = new VBox(18);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(280);
        sidebar.setPadding(new Insets(24, 16, 18, 16));

        HBox brand = new HBox(11, new Label("D"), new VBox(2,
                new Label("DEXTER"), new Label("WHATSAPP DESKTOP")));
        brand.getStyleClass().add("brand");
        brand.getChildren().get(0).getStyleClass().add("brand-mark");
        ((VBox) brand.getChildren().get(1)).getChildren().get(0).getStyleClass().add("brand-name");
        ((VBox) brand.getChildren().get(1)).getChildren().get(1).getStyleClass().add("brand-caption");

        HBox sectionHeading = new HBox(8, new Label("YOUR ACCOUNTS"), spacer(), new Label("LOCAL"));
        sectionHeading.getStyleClass().add("section-heading");
        sessionList.getStyleClass().add("session-list");
        sessionList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Session session, boolean empty) {
                super.updateItem(session, empty);
                if (empty || session == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    Label avatar = new Label(session.name().substring(0, 1).toUpperCase());
                    avatar.getStyleClass().add("account-avatar");
                    Label name = new Label(session.name());
                    name.getStyleClass().add("account-name");
                    Label state = new Label(session.webView() == null ? "Ready to connect" : "WhatsApp Web");
                    state.getStyleClass().add("account-state");
                    VBox details = new VBox(4, name, state);
                    HBox row = new HBox(11, avatar, details);
                    row.setAlignment(Pos.CENTER_LEFT);
                    setGraphic(row);
                }
            }
        });
        sessionList.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            if (selected != null) showSession(selected);
        });
        VBox.setVgrow(sessionList, Priority.ALWAYS);

        Button addButton = new Button("＋   Add account");
        addButton.getStyleClass().add("add-account-button");
        addButton.setMaxWidth(Double.MAX_VALUE);
        addButton.setOnAction(event -> addSession());

        Label privacyNote = new Label("Sessions are stored in separate local profile folders on this device.");
        privacyNote.getStyleClass().add("privacy-note");
        privacyNote.setWrapText(true);
        sidebar.getChildren().addAll(brand, sectionHeading, sessionList, addButton, privacyNote);
        return sidebar;
    }

    private Node createWorkspace() {
        BorderPane workspace = new BorderPane();
        workspace.getStyleClass().add("workspace");
        HBox toolbar = new HBox(10);
        toolbar.getStyleClass().add("toolbar");
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.setPadding(new Insets(14, 22, 14, 22));
        for (Button button : List.of(backButton, forwardButton, reloadButton)) {
            button.getStyleClass().add("nav-button");
            button.setDisable(true);
        }
        backButton.setOnAction(event -> navigate("history.back()"));
        forwardButton.setOnAction(event -> navigate("history.forward()"));
        reloadButton.setOnAction(event -> { if (engine() != null) engine().reload(); });
        toolbar.getChildren().addAll(backButton, forwardButton, reloadButton, connectionStatus, spacer());

        VBox welcome = createWelcome();
        browserArea.getStyleClass().add("browser-area");
        browserArea.getChildren().setAll(welcome);
        workspace.setTop(toolbar);
        workspace.setCenter(browserArea);
        return workspace;
    }

    private VBox createWelcome() {
        VBox welcome = new VBox(12, new Label("✳"), pageTitle, pageSubtitle);
        welcome.setAlignment(Pos.CENTER);
        welcome.getStyleClass().add("welcome-card");
        welcome.getChildren().get(0).getStyleClass().add("welcome-icon");
        pageTitle.getStyleClass().add("welcome-title");
        pageSubtitle.getStyleClass().add("welcome-subtitle");
        pageSubtitle.setWrapText(true);
        pageSubtitle.setMaxWidth(410);
        return welcome;
    }

    public void restoreSessions() {
        try {
            Files.createDirectories(dataDirectory.resolve("profiles"));
            String[] ids = preferences.get("sessionIds", "").split(",");
            for (String id : ids) {
                if (id.isBlank()) continue;
                String name = preferences.get("session." + id + ".name", "WhatsApp account");
                Session session = new Session(id, name);
                sessions.add(session);
                sessionList.getItems().add(session);
            }
        } catch (IOException exception) {
            showError("Could not open Dexter's local data folder", exception.getMessage());
        }
    }

    private void addSession() {
        TextInputDialog dialog = new TextInputDialog("WhatsApp account " + (sessions.size() + 1));
        dialog.setTitle("Add account");
        dialog.setHeaderText("Give this session a name");
        dialog.setContentText("Account name:");
        Optional<String> result = dialog.showAndWait();
        result.map(String::trim).filter(name -> !name.isEmpty()).ifPresent(this::createSession);
    }

    private void createSession(String name) {
        String id = UUID.randomUUID().toString();
        try {
            Path profile = dataDirectory.resolve("profiles").resolve(id);
            Files.createDirectories(profile);
            Session session = new Session(id, name);
            WebView webView = new WebView();
            webView.setContextMenuEnabled(true);
            WebEngine engine = webView.getEngine();
            engine.setUserDataDirectory(profile.toFile());
            engine.setJavaScriptEnabled(true);
            session.setWebView(webView);
            engine.load(WHATSAPP_URL);
            sessions.add(session);
            sessionList.getItems().add(session);
            persistSessions();
            sessionList.getSelectionModel().select(session);
            sessionList.refresh();
        } catch (IOException | RuntimeException exception) {
            showError("Could not create this account profile", exception.getMessage());
        }
    }

    private void showSession(Session session) {
        activeSession = session;
        WebView view = session.webView();
        if (view == null) {
            // This session has been saved but not opened in this app run yet.
            try {
                Path profile = dataDirectory.resolve("profiles").resolve(session.id());
                Files.createDirectories(profile);
                view = new WebView();
                view.setContextMenuEnabled(true);
                WebEngine engine = view.getEngine();
                engine.setUserDataDirectory(profile.toFile());
                engine.setJavaScriptEnabled(true);
                session.setWebView(view);
                engine.load(WHATSAPP_URL);
                sessionList.refresh();
            } catch (IOException | RuntimeException exception) {
                showError("Could not open this account profile", exception.getMessage());
                return;
            }
        }
        browserArea.getChildren().setAll(view);
        pageTitle.setText(session.name());
        pageSubtitle.setText("Scan the QR code with WhatsApp on your phone to link this session.");
        connectionStatus.setText("●  " + session.name());
        connectionStatus.getStyleClass().add("connection-status");
        backButton.setDisable(false);
        forwardButton.setDisable(false);
        reloadButton.setDisable(false);
    }

    private WebEngine engine() {
        return activeSession == null || activeSession.webView() == null ? null : activeSession.webView().getEngine();
    }

    private void navigate(String script) {
        if (engine() != null) engine().executeScript(script);
    }

    private void persistSessions() {
        String ids = sessions.stream().map(Session::id).reduce((left, right) -> left + "," + right).orElse("");
        preferences.put("sessionIds", ids);
        sessions.forEach(session -> preferences.put("session." + session.id() + ".name", session.name()));
    }

    private static Region spacer() {
        Region region = new Region();
        HBox.setHgrow(region, Priority.ALWAYS);
        return region;
    }

    private static void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Dexter");
        alert.setHeaderText(title);
        alert.setContentText(message == null ? "An unexpected error occurred." : message);
        alert.showAndWait();
    }

}
