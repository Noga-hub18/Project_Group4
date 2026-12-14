package common.protocol;

import java.io.Serializable;

// The payload of an UPDATE_RESOURCE request (goes inside the MessageEnvelope):
// which item, the version the client saw, and the new values.
public class EquipmentUpdatesPayload implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int equipmentId;
    private final int seenVersion;
    private final EquipmentEditRequest changes;

    // Creates the payload with the item id, the version the client saw, and the changes.
    public EquipmentUpdatesPayload(int equipmentId, int seenVersion, EquipmentEditRequest changes) {
        this.equipmentId = equipmentId;
        this.seenVersion = seenVersion;
        this.changes = changes;
    }

    // Returns the id of the equipment to update.
    public int getEquipmentId() {
        return equipmentId;
    }

    // Returns the version the client saw when the user chose the change.
    public int getSeenVersion() {
        return seenVersion;
    }

    // Returns the new values to set.
    public EquipmentEditRequest getChanges() {
        return changes;
    }
}