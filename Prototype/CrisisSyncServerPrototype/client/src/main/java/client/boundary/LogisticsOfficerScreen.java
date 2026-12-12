package client.boundary;

import client.control.ClientResourceController;
import client.control.ResourceUpdateListener;
import common.entity.Equipment;
import common.entity.EquipmentType;
import common.entity.ResourceStatus;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Function;

// The logistics officer screen: shows the equipment table and lets the user update an item.
// It sends every request through ClientResourceController and receives the answers
// through ResourceUpdateListener (it never builds or sends Messages itself).
public class LogisticsOfficerScreen implements ResourceUpdateListener {

    // The table and its columns (connected to the fx:id names in EquipmentTable.fxml)
    @FXML private TableView<Equipment> equipmentTable;
    @FXML private TableColumn<Equipment, Integer> idColumn;
    @FXML private TableColumn<Equipment, EquipmentType> typeColumn;
    @FXML private TableColumn<Equipment, ResourceStatus> statusColumn;
    @FXML private TableColumn<Equipment, Integer> stationColumn;
    @FXML private TableColumn<Equipment, Integer> engineHoursColumn;
    @FXML private TableColumn<Equipment, String> lastUpdateColumn;
    @FXML private TableColumn<Equipment, Integer> versionColumn;

    // The update area at the bottom of the screen
    @FXML private ComboBox<ResourceStatus> statusComboBox;
    @FXML private TextField stationField;
    @FXML private Label messageLabel;

    // Header and summary (visual only)
    @FXML private Label connectionLabel;
    @FXML private Label selectionLabel;
    @FXML private Label totalCountLabel;
    @FXML private Label availableCountLabel;
    @FXML private Label reservedCountLabel;
    @FXML private Label outOfServiceCountLabel;

    // The rows of the table. When this list changes, the table updates by itself.
    private final ObservableList<Equipment> equipmentList = FXCollections.observableArrayList();

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy  HH:mm:ss");

    // The client controller this screen sends its requests through (set by the login screen).
    private ClientResourceController controller;

    // True after the user pressed "Refresh", so only that load shows "Equipment loaded"
    // (an automatic reload after a conflict keeps the conflict message on screen).
    private boolean loadRequestedByUser = false;

    // Called by the login screen right after this screen is opened:
    // listen to the controller's answers and load the real table from the server.
    public void setController(ClientResourceController controller) {
        this.controller = controller;
        controller.setListener(this);
        controller.getEquipmentPool();
    }

    // Shows which server this station is connected to (header chip).
    public void setConnectionInfo(String host, int port) {
        connectionLabel.setText("●  Connected to " + host + ":" + port);
    }

    // JavaFX calls this automatically after loading the FXML.
    @FXML
    public void initialize() {
        // Tell each column which value to take from the Equipment of its row
        idColumn.setCellValueFactory(row -> new SimpleObjectProperty<>(row.getValue().getResourceId()));
        typeColumn.setCellValueFactory(row -> new SimpleObjectProperty<>(row.getValue().getType()));
        statusColumn.setCellValueFactory(row -> new SimpleObjectProperty<>(row.getValue().getStatus()));
        stationColumn.setCellValueFactory(row -> new SimpleObjectProperty<>(row.getValue().getCurrentStationId()));
        engineHoursColumn.setCellValueFactory(row -> new SimpleObjectProperty<>(row.getValue().getEngineHours()));
        lastUpdateColumn.setCellValueFactory(row -> new SimpleObjectProperty<>(
                row.getValue().getLastStatusUpdate() == null
                        ? "" : row.getValue().getLastStatusUpdate().format(DATE_FORMAT)));
        versionColumn.setCellValueFactory(row -> new SimpleObjectProperty<>(row.getValue().getVersion()));

        // How each column looks (text format, colored status badge)
        idColumn.setCellFactory(col -> textCell(id -> "#" + id, "cell-strong"));
        typeColumn.setCellFactory(col -> textCell(type -> pretty(type.name()), "cell-strong"));
        statusColumn.setCellFactory(col -> statusBadgeCell());
        stationColumn.setCellFactory(col -> textCell(st -> "Station " + st, null));
        engineHoursColumn.setCellFactory(col -> textCell(h -> String.format("%,d h", h), null));
        lastUpdateColumn.setCellFactory(col -> textCell(t -> t, "cell-muted"));
        versionColumn.setCellFactory(col -> textCell(v -> "v" + v, "cell-muted"));

        // Connect the list to the table; columns share the full width (no empty extra column)
        equipmentTable.setItems(equipmentList);
        equipmentTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        // Only the 3 statuses allowed for equipment in the assignment (no NOT_AVAILABLE)
        statusComboBox.getItems().setAll(
                ResourceStatus.AVAILABLE,
                ResourceStatus.RESERVED,
                ResourceStatus.OUT_OF_SERVICE);
        statusComboBox.setCellFactory(list -> statusListCell());
        statusComboBox.setButtonCell(statusListCell());

        // Live summary tiles and the "selected item" line
        equipmentList.addListener((ListChangeListener<Equipment>) change -> updateSummary());
        equipmentTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldItem, item) -> updateSelectionLabel(item));
        updateSummary();
    }

    // ---------------- Button handlers ----------------

    // "Refresh" button: asks the server for the full equipment table (READ).
    @FXML
    public void onViewEquipmentPoolClicked() {
        loadRequestedByUser = true;
        showInfo("Loading equipment...");
        controller.getEquipmentPool();
    }

    // "Update item" button: checks the input and sends the update request (WRITE).
    @FXML
    public void onUpdateEquipmentClicked() {
        // 1. A row must be selected
        Equipment selected = equipmentTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showMessage("Please select an equipment item in the table", true);
            return;
        }

        // 2. Read the new status (null = do not change)
        ResourceStatus newStatus = statusComboBox.getValue();

        // 3. Read the new station (empty = do not change; otherwise a number greater than 0)
        Integer newStationId = null;
        String stationText = stationField.getText().trim();
        if (!stationText.isEmpty()) {
            try {
                newStationId = Integer.parseInt(stationText);
            } catch (NumberFormatException e) {
                showMessage("Station must be a whole number", true);
                return;
            }
            if (newStationId <= 0) {
                showMessage("Station must be greater than 0", true);
                return;
            }
        }

        // 4. At least one field must change
        if (newStatus == null && newStationId == null) {
            showMessage("Choose a new status or a new station", true);
            return;
        }

        // 5. Send it with the item id and the version this screen saw (used for the optimistic lock)
        showInfo("Updating equipment #" + selected.getResourceId() + "...");
        controller.updateEquipment(selected.getResourceId(), selected.getVersion(),
                newStatus, newStationId);
    }

    // ---------------- Reactions to server answers ----------------
    // These are called on the network thread, so each one moves to the JavaFX thread first.

    // The full table arrived (answer to GET_RESOURCES).
    @Override
    public void onEquipmentLoaded(List<Equipment> equipment) {
        Platform.runLater(() -> {
            showEquipment(equipment);
            if (loadRequestedByUser) {
                showMessage("Equipment loaded  ·  " + equipment.size() + " items", false);
                loadRequestedByUser = false;
            }
        });
    }

    // MY update won: replace the row and show the green success message.
    @Override
    public void onMyUpdateSucceeded(Equipment fresh) {
        Platform.runLater(() -> {
            replaceRow(fresh);
            statusComboBox.setValue(null);
            stationField.clear();
            showMessage("Equipment #" + fresh.getResourceId() + " updated successfully  ·  now "
                    + pretty(fresh.getStatus().name()) + " at station " + fresh.getCurrentStationId(), false);
        });
    }

    // Someone's update was broadcast to all clients (live sync): just replace the row.
    @Override
    public void onResourceUpdated(Equipment fresh) {
        Platform.runLater(() -> replaceRow(fresh));
    }

    // Another client updated the item first (answer CONFLICT).
    // The controller reloads the table right after, so it shows the real state.
    @Override
    public void onConflict(String text) {
        Platform.runLater(() -> {
            showMessage("Conflict  ·  the item was changed by another station", true);
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Update conflict");
            alert.setHeaderText("Someone else updated this item first");
            alert.setContentText(text);
            URL theme = getClass().getResource("/client/boundary/theme.css");
            if (theme != null) {
                alert.getDialogPane().getStylesheets().add(theme.toExternalForm());
            }
            alert.showAndWait();
        });
    }

    // A server error or a lost connection.
    @Override
    public void onError(String text) {
        Platform.runLater(() -> showMessage(text, true));
    }

    // ---------------- Screen helpers ----------------

    // Replaces all the rows in the table.
    public void showEquipment(List<Equipment> items) {
        equipmentList.setAll(items);
    }

    // Replaces one row with the fresh item from the server.
    private void replaceRow(Equipment fresh) {
        for (int i = 0; i < equipmentList.size(); i++) {
            if (equipmentList.get(i).getResourceId() == fresh.getResourceId()) {
                equipmentList.set(i, fresh);
                return;
            }
        }
        equipmentList.add(fresh);
    }

    // Shows a green message (success) or a red message (error) at the bottom.
    // In the class diagram this method belongs to BaseScreen.
    public void showMessage(String message, boolean isError) {
        setMessage(message, isError ? "error" : "success");
    }

    private void showInfo(String message) {
        setMessage(message, "info");
    }

    private void setMessage(String message, String kind) {
        messageLabel.setText(message);
        messageLabel.getStyleClass().removeAll("message", "success", "error", "info");
        messageLabel.getStyleClass().addAll("message", kind);
    }

    // ---------------- Visual helpers (formatting only) ----------------

    // Counts for the 4 summary tiles.
    private void updateSummary() {
        long available = equipmentList.stream().filter(e -> e.getStatus() == ResourceStatus.AVAILABLE).count();
        long reserved = equipmentList.stream().filter(e -> e.getStatus() == ResourceStatus.RESERVED).count();
        long out = equipmentList.stream().filter(e -> e.getStatus() == ResourceStatus.OUT_OF_SERVICE).count();
        totalCountLabel.setText(String.valueOf(equipmentList.size()));
        availableCountLabel.setText(String.valueOf(available));
        reservedCountLabel.setText(String.valueOf(reserved));
        outOfServiceCountLabel.setText(String.valueOf(out));
    }

    // "#101  ·  Ambulance  ·  Available  ·  v1" for the selected row.
    private void updateSelectionLabel(Equipment item) {
        if (item == null) {
            selectionLabel.setText("Select an item in the table");
        } else {
            selectionLabel.setText("#" + item.getResourceId() + "  ·  " + pretty(item.getType().name())
                    + "  ·  " + pretty(item.getStatus().name()) + "  ·  v" + item.getVersion());
        }
    }

    // FIRE_TRUCK -> "Fire Truck"
    private static String pretty(String enumName) {
        StringBuilder sb = new StringBuilder();
        for (String word : enumName.toLowerCase().split("_")) {
            if (word.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return sb.toString();
    }

    private static String badgeClass(ResourceStatus status) {
        return switch (status) {
            case AVAILABLE -> "badge-available";
            case RESERVED -> "badge-reserved";
            case OUT_OF_SERVICE -> "badge-out";
            default -> "badge-neutral";
        };
    }

    // A table cell that shows its value as formatted text (optionally with a style class).
    private static <T> TableCell<Equipment, T> textCell(Function<T, String> format, String styleClass) {
        return new TableCell<>() {
            @Override
            protected void updateItem(T value, boolean empty) {
                super.updateItem(value, empty);
                getStyleClass().removeAll("cell-strong", "cell-muted");
                if (empty || value == null) {
                    setText(null);
                } else {
                    setText(format.apply(value));
                    if (styleClass != null) {
                        getStyleClass().add(styleClass);
                    }
                }
            }
        };
    }

    // A table cell that shows the status as a colored pill (green / amber / red).
    private static TableCell<Equipment, ResourceStatus> statusBadgeCell() {
        return new TableCell<>() {
            private final Label badge = new Label();

            @Override
            protected void updateItem(ResourceStatus status, boolean empty) {
                super.updateItem(status, empty);
                setText(null);
                if (empty || status == null) {
                    setGraphic(null);
                } else {
                    badge.setText(pretty(status.name()));
                    badge.getStyleClass().setAll("badge", badgeClass(status));
                    setGraphic(badge);
                }
            }
        };
    }

    // How a status looks inside the combo box ("Out Of Service" instead of OUT_OF_SERVICE).
    private ListCell<ResourceStatus> statusListCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(ResourceStatus status, boolean empty) {
                super.updateItem(status, empty);
                setText(empty || status == null ? statusComboBox.getPromptText() : pretty(status.name()));
            }
        };
    }
}
