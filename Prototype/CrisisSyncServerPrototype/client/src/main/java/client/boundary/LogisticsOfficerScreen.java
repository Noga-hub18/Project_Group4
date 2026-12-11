package client.boundary;

import common.entity.Equipment;
import common.entity.EquipmentType;
import common.entity.ResourceStatus;
import common.protocol.EquipmentEditRequest;
import common.protocol.EquipmentUpdatesPayload;
import common.protocol.Message;
import common.protocol.MessageType;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

// The logistics officer screen: shows the equipment table and lets the user update an item.
public class LogisticsOfficerScreen {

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

    // The rows of the table. When this list changes, the table updates by itself.
    private final ObservableList<Equipment> equipmentList = FXCollections.observableArrayList();

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    // JavaFX calls this automatically after loading the FXML.
    @FXML
    public void initialize() {
        // Tell each column which value to take from the Equipment of its row
        idColumn.setCellValueFactory(row -> new SimpleObjectProperty<>(row.getValue().getResourceId()));
        typeColumn.setCellValueFactory(row -> new SimpleObjectProperty<>(row.getValue().getType()));
        statusColumn.setCellValueFactory(row -> new SimpleObjectProperty<>(row.getValue().getStatus()));
        stationColumn.setCellValueFactory(row -> new SimpleObjectProperty<>(row.getValue().getCurrentStationId()));
        engineHoursColumn.setCellValueFactory(row -> new SimpleObjectProperty<>(row.getValue().getEngineHours()));
        lastUpdateColumn.setCellValueFactory(row ->
                new SimpleObjectProperty<>(row.getValue().getLastStatusUpdate().format(DATE_FORMAT)));
        versionColumn.setCellValueFactory(row -> new SimpleObjectProperty<>(row.getValue().getVersion()));

        // Connect the list to the table
        equipmentTable.setItems(equipmentList);

        // Only the 3 statuses allowed for equipment in the assignment (no NOT_AVAILABLE)
        statusComboBox.getItems().setAll(
                ResourceStatus.AVAILABLE,
                ResourceStatus.RESERVED,
                ResourceStatus.OUT_OF_SERVICE);

        // TEMPORARY: fake data until the server connection is ready
        showEquipment(createMockData());
    }

    // ---------------- Button handlers ----------------

    // "Load Equipment" button: asks for the full equipment table (READ).
    @FXML
    public void onViewEquipmentPoolClicked() {
        // TODO: when part 4 is ready, send a GET_RESOURCES request through ClientResourceController
        showEquipment(createMockData());   // TEMPORARY
        showMessage("Equipment loaded", false);
    }

    // "Update" button: checks the input and builds the update request (WRITE).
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

        // 4. Fill the form: status, station, engine hours (null = no change)
        EquipmentEditRequest changes = new EquipmentEditRequest(newStatus, newStationId, null);
        if (!changes.hasChanges()) {
            showMessage("Choose a new status or a new station", true);
            return;
        }

        // 5. Put it in the envelope with the item id and the version this screen saw
        EquipmentUpdatesPayload payload =
                new EquipmentUpdatesPayload(selected.getResourceId(), selected.getVersion(), changes);
        Message request = new Message(MessageType.UPDATE_RESOURCE, payload);

        // TODO: when part 4 is ready, send "request" through ClientResourceController
        //       and wait for the server's answer instead of the fake one below.
        onResourceUpdated(createMockUpdatedItem(selected, newStatus, newStationId));   // TEMPORARY
    }

    // ---------------- Reactions to server answers ----------------

    // Replaces all the rows in the table (answer to GET_RESOURCES).
    public void showEquipment(List<Equipment> items) {
        equipmentList.setAll(items);
    }

    // One item was updated (answer RESOURCE_UPDATED): replace its row with the fresh one.
    public void onResourceUpdated(Equipment fresh) {
        for (int i = 0; i < equipmentList.size(); i++) {
            if (equipmentList.get(i).getResourceId() == fresh.getResourceId()) {
                equipmentList.set(i, fresh);
                break;
            }
        }
        showMessage("Equipment " + fresh.getResourceId() + " updated successfully", false);
    }

    // Another client updated the item first (answer CONFLICT).
    public void onConflict(String text) {
        showMessage("Conflict - the item was changed by another user", true);
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Update conflict");
        alert.setHeaderText("Someone else updated this item first");
        alert.setContentText(text);
        alert.showAndWait();
    }

    // Shows a green message (success) or a red message (error) at the bottom.
    // In the class diagram this method belongs to BaseScreen.
    public void showMessage(String message, boolean isError) {
        messageLabel.setText(message);
        messageLabel.setStyle(isError ? "-fx-text-fill: red;" : "-fx-text-fill: green;");
    }

    // ---------------- TEMPORARY helpers (until the server is connected) ----------------

    // The same 5 rows as the SQL script in the assignment.
    private List<Equipment> createMockData() {
        LocalDateTime now = LocalDateTime.now();
        return List.of(
                new Equipment(101, EquipmentType.AMBULANCE,            ResourceStatus.AVAILABLE,      1, 420,  now, 1),
                new Equipment(102, EquipmentType.FIRE_TRUCK,           ResourceStatus.AVAILABLE,      1, 890,  now, 1),
                new Equipment(103, EquipmentType.BULLDOZER,            ResourceStatus.OUT_OF_SERVICE, 2, 1540, now, 1),
                new Equipment(104, EquipmentType.DECONTAMINATION_TENT, ResourceStatus.AVAILABLE,      3, 110,  now, 1),
                new Equipment(105, EquipmentType.GENERATOR,            ResourceStatus.RESERVED,       2, 630,  now, 1)
        );
    }

    // Pretends to be the server: returns the item after the update, with version + 1.
    private Equipment createMockUpdatedItem(Equipment old, ResourceStatus newStatus, Integer newStationId) {
        return new Equipment(
                old.getResourceId(),
                old.getType(),
                newStatus != null ? newStatus : old.getStatus(),
                newStationId != null ? newStationId : old.getCurrentStationId(),
                old.getEngineHours(),
                LocalDateTime.now(),
                old.getVersion() + 1);
    }
}