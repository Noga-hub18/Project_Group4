package server.control;

import common.entity.Equipment;
import common.entity.Resource;
import common.entity.ResourceStatus;
import common.protocol.EquipmentEditRequest;
import common.protocol.EquipmentUpdatesPayload;
import il.ac.braude.ocsfplus.protocol.MessageEnvelope;
import server.dao.ResourceDAO;

import java.sql.SQLException;
import java.util.List;

// Handles resource requests (the business logic). It checks the request, calls the DAO,
// and returns the answer envelope with the right OCSF+ status. It does not send anything:
// CrisisSyncServer sends the answer and the live-update push.
public class ResourceManagerController {

    private final ResourceDAO resourceDAO = new ResourceDAO();

    // GET_RESOURCES: returns all the resources, for the client's table.
    public MessageEnvelope getAllResources(MessageEnvelope request) {
        try {
            List<Resource> resources = resourceDAO.findAll();
            return MessageEnvelope.ok(request, MessageEnvelope.serializableList(resources));
        } catch (SQLException e) {
            return MessageEnvelope.error(request, "Could not load resources: " + e.getMessage());
        }
    }

    // UPDATE_RESOURCE: updates one resource with the optimistic lock.
    // OK with the fresh item if it worked, CONFLICT if another client updated it first,
    // BAD_REQUEST if the item cannot be reserved (it is not Available) or the request is wrong,
    // ERROR if the DB failed.
    public MessageEnvelope updateResource(MessageEnvelope request) {
        EquipmentUpdatesPayload payload = request.payloadAs(EquipmentUpdatesPayload.class);
        if (payload == null) {
            return MessageEnvelope.badRequest(request, "UPDATE_RESOURCE needs an EquipmentUpdatesPayload");
        }
        int equipmentId = payload.getEquipmentId();
        EquipmentEditRequest changes = payload.getChanges();

        // 1. Check the request before going to the DB
        if (changes == null || !changes.hasChanges()) {
            return MessageEnvelope.badRequest(request, "Nothing to update");
        }
        if (changes.getNewStationId() != null && changes.getNewStationId() <= 0) {
            return MessageEnvelope.badRequest(request, "Station ID must be greater than 0");
        }

        try {
            // 2. Try the update (the version check happens inside the DAO)
            boolean updated = resourceDAO.edit(equipmentId, payload.getSeenVersion(), changes);
            if (!updated) {
                return explainFailedUpdate(request, equipmentId, payload.getSeenVersion(), changes);
            }

            // 3. Read the item again: the DB set the new version and update time
            Resource fresh = resourceDAO.findById(equipmentId);
            if (fresh == null) {
                return MessageEnvelope.notFound(request, "Equipment " + equipmentId + " not found");
            }
            return MessageEnvelope.ok(request, fresh);

        } catch (SQLException e) {
            return MessageEnvelope.error(request, "Update failed: " + e.getMessage());
        }
    }

    // The update changed 0 rows. Finds out why, so the user gets the right message:
    // - the version changed            -> CONFLICT (another station updated it first)
    // - same version but not Available -> BAD_REQUEST (only Available equipment can be reserved)
    private MessageEnvelope explainFailedUpdate(MessageEnvelope request, int equipmentId,
                                                int seenVersion, EquipmentEditRequest changes) throws SQLException {
        Resource current = resourceDAO.findById(equipmentId);
        if (current == null) {
            return MessageEnvelope.notFound(request, "Equipment " + equipmentId + " not found");
        }
        boolean sameVersion = current instanceof Equipment equipment && equipment.getVersion() == seenVersion;
        if (sameVersion && changes.getNewStatus() == ResourceStatus.RESERVED
                && current.getStatus() != ResourceStatus.AVAILABLE) {
            return MessageEnvelope.badRequest(request, "Equipment " + equipmentId + " is "
                    + statusText(current.getStatus()) + ". Only Available equipment can be reserved.");
        }
        return MessageEnvelope.conflict(request, "Equipment " + equipmentId
                + " was changed by another station first. Your table is updated, try again.");
    }

    // "OUT_OF_SERVICE" -> "Out of service", for messages shown to the user.
    private static String statusText(ResourceStatus status) {
        String text = status.name().replace('_', ' ').toLowerCase();
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
