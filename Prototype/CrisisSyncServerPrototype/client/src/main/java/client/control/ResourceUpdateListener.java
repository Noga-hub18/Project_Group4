package client.control;

import common.entity.Equipment;

import java.util.List;

// What ClientResourceController reports back to its screen (Observer pattern).
// The equipment screen implements it, so the controller never depends on a screen
// class or on JavaFX. All methods are called on the network thread: the screen
// must switch to the JavaFX thread itself (Platform.runLater).
public interface ResourceUpdateListener {

    // The full equipment table arrived (answer to getEquipmentPool()).
    void onEquipmentLoaded(List<Equipment> equipment);

    // MY update succeeded: replace the row and show the green success message.
    void onMyUpdateSucceeded(Equipment fresh);

    // Someone's update succeeded (broadcast to every client): just replace the row.
    void onResourceUpdated(Equipment fresh);

    // My update lost the race (or the item was not available).
    void onConflict(String text);

    // Any other problem (server error, lost connection).
    void onError(String text);
}
