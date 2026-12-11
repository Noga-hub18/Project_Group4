package common.protocol;
import common.entity.ResourceStatus;

import java.io.Serializable;

// The new values for one equipment edit. A null value means "do not change this field".
// Sent from the client to the server, so it must be Serializable.
public class EquipmentEditRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private final ResourceStatus newStatus;
    private final Integer newStationId;
    private final Integer newEngineHours;

    // Creates the request. Order: status, station, engine hours.
    // Pass null for every field that does not change.
    public EquipmentEditRequest(ResourceStatus newStatus, Integer newStationId,
                                Integer newEngineHours) {
        this.newStatus = newStatus;
        this.newStationId = newStationId;
        this.newEngineHours = newEngineHours;
    }

    // Returns the new status, or null if the status does not change.
    public ResourceStatus getNewStatus() {
        return newStatus;
    }

    // Returns the new station id, or null if the station does not change.
    public Integer getNewStationId() {
        return newStationId;
    }

    // Returns the new engine hours, or null if they do not change.
    public Integer getNewEngineHours() {
        return newEngineHours;
    }

    // Returns true if at least one field is going to change.
    public boolean hasChanges() {
        return newStatus != null || newStationId != null || newEngineHours != null;
    }
}