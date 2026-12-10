package server;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.ListView;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Boundary controller for the Server JavaFX Monitor UI.
 * Displays live connected/disconnected clients and a real-time Concurrency & Audit Log.
 */
public class ServerMonitorScreen {

    @FXML
    private TableView<ClientRow> clientsTable;

    @FXML
    private TableColumn<ClientRow, String> ipColumn;

    @FXML
    private TableColumn<ClientRow, String> hostColumn;

    @FXML
    private TableColumn<ClientRow, String> statusColumn;

    @FXML
    private ListView<String> auditLogList;

    private final ObservableList<ClientRow> clients = FXCollections.observableArrayList();
    private final ObservableList<String> logEntries = FXCollections.observableArrayList();
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    @FXML
    public void initialize() {
        // Bind TableView columns to ClientRow observable properties
        ipColumn.setCellValueFactory(cellData -> cellData.getValue().ipProperty());
        hostColumn.setCellValueFactory(cellData -> cellData.getValue().hostNameProperty());
        statusColumn.setCellValueFactory(cellData -> cellData.getValue().statusProperty());

        // Custom CellFactory to color CONNECTED in green and DISCONNECTED in red
        statusColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(status);
                    if ("CONNECTED".equals(status)) {
                        setStyle("-fx-text-fill: #1b8a3e; -fx-font-weight: bold;");
                    } else {
                        setStyle("-fx-text-fill: #c62828; -fx-font-weight: bold;");
                    }
                }
            }
        });

        clientsTable.setItems(clients);
        auditLogList.setItems(logEntries);
    }

    /**
     * Called by CrisisSyncServer when a client connects.
     * Wrapped in Platform.runLater because OCSF invokes callbacks on a background network thread.
     */
    public void showClientConnected(String ip, String host) {
        Platform.runLater(() -> {
            // If the client reconnected, update its existing row back to CONNECTED
            for (ClientRow row : clients) {
                if (row.getIp().equals(ip)) {
                    row.setHostName(host);
                    row.setStatus("CONNECTED");
                    return;
                }
            }
            clients.add(new ClientRow(ip, host, "CONNECTED"));
        });
    }

    /**
     * Marks an existing client as DISCONNECTED without removing its row from the table.
     */
    public void showClientDisconnected(String ip) {
        Platform.runLater(() -> {
            for (ClientRow row : clients) {
                if (row.getIp().equals(ip)) {
                    row.setStatus("DISCONNECTED");
                    return;
                }
            }
        });
    }

    /**
     * Appends a timestamped event line (SELECT, UPDATE, or Race Conflict) and auto-scrolls to the bottom.
     */
    public void appendLog(String line) {
        Platform.runLater(() -> {
            String timestamp = LocalTime.now().format(TIME_FMT);
            logEntries.add("[" + timestamp + "] " + line);
            auditLogList.scrollTo(logEntries.size() - 1);
        });
    }
}