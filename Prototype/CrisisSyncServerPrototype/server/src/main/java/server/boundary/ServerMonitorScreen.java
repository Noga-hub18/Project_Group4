package server.boundary;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Boundary controller for the Server JavaFX Monitor UI.
 * Displays live connected/disconnected clients and a real-time Concurrency & Audit Log.
 * Implements ServerEventListener, so CrisisSyncServer reports to it without knowing JavaFX.
 */
public class ServerMonitorScreen implements ServerEventListener {

    @FXML
    private Label serverInfoLabel;

    @FXML
    private TableView<ClientRow> clientsTable;

    @FXML
    private TableColumn<ClientRow, String> clientColumn;

    @FXML
    private TableColumn<ClientRow, String> ipColumn;

    @FXML
    private TableColumn<ClientRow, String> hostColumn;

    @FXML
    private TableColumn<ClientRow, String> statusColumn;

    @FXML
    private ListView<String> auditLogList;

    // Header and summary tiles (visual only)
    @FXML private Circle liveDot;
    @FXML private Label connectedCountLabel;
    @FXML private Label readsCountLabel;
    @FXML private Label writesCountLabel;
    @FXML private Label conflictsCountLabel;

    private final ObservableList<ClientRow> clients = FXCollections.observableArrayList();
    private final ObservableList<String> logEntries = FXCollections.observableArrayList();
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private int reads = 0;
    private int writes = 0;
    private int conflicts = 0;

    @FXML
    public void initialize() {
        // Bind TableView columns to ClientRow observable properties
        clientColumn.setCellValueFactory(cellData -> cellData.getValue().clientLabelProperty());
        ipColumn.setCellValueFactory(cellData -> cellData.getValue().ipProperty());
        hostColumn.setCellValueFactory(cellData -> cellData.getValue().hostNameProperty());
        statusColumn.setCellValueFactory(cellData -> cellData.getValue().statusProperty());

        // Status as a colored pill: CONNECTED in green, DISCONNECTED in red
        statusColumn.setCellFactory(col -> new TableCell<>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                setText(null);
                if (empty || status == null) {
                    setGraphic(null);
                } else {
                    badge.setText("●  " + status);
                    badge.getStyleClass().setAll("badge",
                            "CONNECTED".equals(status) ? "badge-available" : "badge-out");
                    setGraphic(badge);
                }
            }
        });

        // Columns share the full width (no empty extra column on the right)
        clientsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        clientsTable.setItems(clients);

        // Audit log: each event type in its own color (READ blue, WRITE green, BLOCKED red...)
        auditLogList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(String line, boolean empty) {
                super.updateItem(line, empty);
                getStyleClass().removeAll("log-read", "log-write", "log-blocked",
                        "log-connect", "log-disconnect", "log-error");
                if (empty || line == null) {
                    setText(null);
                } else {
                    setText(line);
                    String kind = logKind(line);
                    if (kind != null) {
                        getStyleClass().add(kind);
                    }
                }
            }
        });
        auditLogList.setItems(logEntries);

        // The LIVE dot pulses while the server window is open
        FadeTransition pulse = new FadeTransition(Duration.seconds(1.1), liveDot);
        pulse.setFromValue(1.0);
        pulse.setToValue(0.25);
        pulse.setAutoReverse(true);
        pulse.setCycleCount(Animation.INDEFINITE);
        pulse.play();
    }

    /**
     * Shows where clients should connect (the server's port and IP addresses).
     */
    public void showServerInfo(String text) {
        Platform.runLater(() -> serverInfoLabel.setText(text));
    }

    /**
     * Called by CrisisSyncServer when a client connects.
     * Wrapped in Platform.runLater because OCSF invokes callbacks on a background network thread.
     */
    @Override
    public void showClientConnected(int clientId, String ip, String host) {
        Platform.runLater(() -> {
            // If a client reconnected from the same computer, turn its old row back to CONNECTED
            boolean reused = false;
            for (ClientRow row : clients) {
                if (row.getIp().equals(ip) && "DISCONNECTED".equals(row.getStatus())) {
                    row.setClientId(clientId);
                    row.setHostName(host);
                    row.setStatus("CONNECTED");
                    reused = true;
                    break;
                }
            }
            if (!reused) {
                clients.add(new ClientRow(clientId, ip, host, "CONNECTED"));
            }
            updateConnectedCount();
        });
    }

    /**
     * Marks an existing client as DISCONNECTED without removing its row from the table.
     */
    @Override
    public void showClientDisconnected(int clientId) {
        Platform.runLater(() -> {
            for (ClientRow row : clients) {
                if (row.getClientId() == clientId) {
                    row.setStatus("DISCONNECTED");
                    break;
                }
            }
            updateConnectedCount();
        });
    }

    /**
     * Appends a timestamped event line (SELECT, UPDATE, or Race Conflict) and auto-scrolls to the bottom.
     */
    @Override
    public void appendLog(String line) {
        Platform.runLater(() -> {
            String timestamp = LocalTime.now().format(TIME_FMT);
            logEntries.add("[" + timestamp + "] " + line);
            auditLogList.scrollTo(logEntries.size() - 1);
            countEvent(line);
        });
    }

    // ---------------- Visual helpers (counters and colors only) ----------------

    private void updateConnectedCount() {
        long connected = clients.stream().filter(r -> "CONNECTED".equals(r.getStatus())).count();
        connectedCountLabel.setText(String.valueOf(connected));
    }

    private void countEvent(String line) {
        if (line.startsWith("READ")) {
            readsCountLabel.setText(String.valueOf(++reads));
        } else if (line.startsWith("WRITE")) {
            writesCountLabel.setText(String.valueOf(++writes));
        } else if (line.startsWith("BLOCKED")) {
            conflictsCountLabel.setText(String.valueOf(++conflicts));
        }
    }

    // Which color a log line gets (by the event word the server writes first).
    private static String logKind(String line) {
        if (line.contains("] READ")) return "log-read";
        if (line.contains("] WRITE")) return "log-write";
        if (line.contains("] BLOCKED")) return "log-blocked";
        if (line.contains("] CONNECTED")) return "log-connect";
        if (line.contains("] DISCONNECTED")) return "log-disconnect";
        if (line.contains("] ERROR") || line.contains("Could not")) return "log-error";
        return null;
    }
}
