package common.entity;

import java.io.Serializable;

// Base class for everything that can be reserved for a task.
// It is abstract, so you cannot create a Resource directly:
// you create an Equipment (or later a StaffMember).
public abstract class Resource implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int resourceId;
    private int currentStationId;
    private ResourceStatus status;

    // Called only by subclasses, through super(...), to set the shared fields.
    protected Resource(int resourceId, int currentStationId, ResourceStatus status) {
        this.resourceId = resourceId;
        this.currentStationId = currentStationId;
        this.status = status;
    }

    // Reserves the resource. Allowed only when it is AVAILABLE.
    public void reserve() {
        if (!isAvailable()) {
            throw new IllegalStateException("Resource is not available");
        }
        status = ResourceStatus.RESERVED;
    }

    // Frees the resource. Allowed only when it is RESERVED.
    public void release() {
        if (status != ResourceStatus.RESERVED) {
            throw new IllegalStateException("Resource is not reserved");
        }
        status = ResourceStatus.AVAILABLE;
    }

    // Moves the resource to another station. The station id must be greater than 0.
    public void updateLocation(int newStationId) {
        if (newStationId <= 0) {
            throw new IllegalArgumentException("Station ID must be greater than 0");
        }
        currentStationId = newStationId;
    }

    // Returns true if the resource is free to be reserved.
    public boolean isAvailable() {
        return status == ResourceStatus.AVAILABLE;
    }

    // Returns the unique id of the resource.
    public int getResourceId() {
        return resourceId;
    }

    // Returns the station where the resource is now.
    public int getCurrentStationId() {
        return currentStationId;
    }

    // Returns the current status of the resource.
    public ResourceStatus getStatus() {
        return status;
    }

    // Changes the status. Only subclasses can call it, so outside code
    // must go through methods that check the rules (reserve, release...).
    protected void setStatus(ResourceStatus status) {
        this.status = status;
    }
}
