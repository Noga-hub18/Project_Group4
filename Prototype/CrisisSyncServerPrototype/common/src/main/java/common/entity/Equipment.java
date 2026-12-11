package common.entity;

import java.time.LocalDateTime;

// A piece of equipment (ambulance, fire truck...). It is a Resource,
// so it also has an id, a station and a status.
public class Equipment extends Resource {
    private static final long serialVersionUID = 1L;
    private EquipmentType type;
    private int version;
    private int engineHours;
    private LocalDateTime lastStatusUpdate;

    // Creates an equipment item with all its values (the DAO builds it from a DB row).

    public Equipment(int resourceId, EquipmentType type, ResourceStatus status,
                     int currentStationId, int engineHours,
                     LocalDateTime lastStatusUpdate, int version)
    {
        // The first three values belong to Resource
        super(resourceId, currentStationId, status);
        this.type = type;
        this.engineHours = engineHours;
        this.lastStatusUpdate = lastStatusUpdate;
        this.version = version;
    }

    // Marks the equipment as broken. Not allowed if it is already out of service.
    public void markOutOfService() {
        if (getStatus() == ResourceStatus.OUT_OF_SERVICE) {
            throw new IllegalStateException(
                    "Equipment of type : %s (id number : %d) is already out of service".formatted(type, getResourceId()));
        }
        setStatus(ResourceStatus.OUT_OF_SERVICE);
    }

    // Brings broken equipment back to work. Allowed only from OUT_OF_SERVICE.
    public void returnToService() {
        if (getStatus() != ResourceStatus.OUT_OF_SERVICE) {
            throw new IllegalStateException(
                    "Equipment of type : %s (id number : %d) is not out of service".formatted(type, getResourceId()));
        }
        setStatus(ResourceStatus.AVAILABLE);
    }

    // Returns the kind of equipment.
    public EquipmentType getType() {
        return type;
    }

    // Returns the version number used to detect conflicting updates.
    public int getVersion() {
        return version;
    }

    // Returns the total engine hours.
    public int getEngineHours() {
        return engineHours;
    }

    // Returns the date and time of the last status change.
    public LocalDateTime getLastStatusUpdate() {
        return lastStatusUpdate;
    }
}