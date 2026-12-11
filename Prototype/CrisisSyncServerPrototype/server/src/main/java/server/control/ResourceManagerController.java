package server.control;
import common.entity.Resource;
import common.protocol.EquipmentEditRequest;
import common.protocol.Message;
import common.protocol.MessageType;
import server.dao.ResourceDAO;

import java.sql.SQLException;
import java.util.List;

// Handles resource requests. It checks the request, calls the DAO,
// and returns the answer message (it does not send anything itself).
public class ResourceManagerController {

    private final ResourceDAO resourceDAO = new ResourceDAO();

    // Returns all the resources, for the client's table.
    public Message getAllResources() {
        try {
            List<Resource> resources = resourceDAO.findAll();
            return new Message(MessageType.GET_RESOURCES, resources);
        } catch (SQLException e) {
            return new Message(MessageType.ERROR, "Could not load resources: " + e.getMessage());
        }
    }

    // Updates one resource. Returns RESOURCE_UPDATED with the fresh item if it worked,
    // CONFLICT if another client updated it first, or ERROR if something is wrong.
    public Message updateResource(int equipmentId, int seenVersion, EquipmentEditRequest changes) {

        // 1. Check the request before going to the DB
        if (changes == null || !changes.hasChanges()) {
            return new Message(MessageType.ERROR, "Nothing to update");
        }
        if (changes.getNewStationId() != null && changes.getNewStationId() <= 0) {
            return new Message(MessageType.ERROR, "Station ID must be greater than 0");
        }

        try {
            // 2. Try the update (the version check happens inside the DAO)
            boolean updated = resourceDAO.edit(equipmentId, seenVersion, changes);
            if (!updated) {
                return new Message(MessageType.CONFLICT,
                        "Equipment " + equipmentId
                                + " was changed by someone else or is not available. Your table is updated, try again.");
            }

            // 3. Read the item again: the DB set the new version and update time
            Resource fresh = resourceDAO.findById(equipmentId);
            if (fresh == null) {
                return new Message(MessageType.ERROR, "Equipment " + equipmentId + " not found");
            }
            return new Message(MessageType.RESOURCE_UPDATED, fresh);

        } catch (SQLException e) {
            return new Message(MessageType.ERROR, "Update failed: " + e.getMessage());
        }
    }
}