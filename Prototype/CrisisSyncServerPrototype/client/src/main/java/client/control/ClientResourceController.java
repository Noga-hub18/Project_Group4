package client.control;

import common.entity.Equipment;
import common.entity.ResourceStatus;
import common.protocol.EquipmentEditRequest;
import common.protocol.EquipmentUpdatesPayload;
import common.protocol.MessageType;
import il.ac.braude.ocsfplus.protocol.MessageEnvelope;
import il.ac.braude.ocsfplus.protocol.ResponseStatus;

import java.util.ArrayList;
import java.util.List;

// Client side of resource management (the equipment table).
// The screen calls getEquipmentPool() and updateEquipment(...); this controller sends the
// request through CrisisSyncClient (OCSF+) and reports the server's answer back to the
// screen through ResourceUpdateListener. It also listens to the RESOURCE_UPDATED push,
// so the table follows every update made by any station (live sync).
public class ClientResourceController extends ClientControl {

    private volatile ResourceUpdateListener listener;

    public ClientResourceController(CrisisSyncClient client) {
        super(client);
        // Live sync: the server pushes every successful update to all clients
        onPush(MessageType.RESOURCE_UPDATED, push -> {
            ResourceUpdateListener l = listener;
            if (l != null && push.getPayload() instanceof Equipment fresh) {
                l.onResourceUpdated(fresh);
            }
        });
    }

    // The screen registers itself to receive the answers.
    public void setListener(ResourceUpdateListener listener) {
        this.listener = listener;
    }

    // ---------------- Requests (called by the screen) ----------------

    // READ: asks the server for the full equipment table.
    public void getEquipmentPool() {
        request(MessageType.GET_RESOURCES, null);
    }

    // WRITE: asks the server to update one item. seenVersion is the version the user
    // saw in the table - the server's optimistic lock uses it to detect a race.
    // Pass null for a field that does not change.
    public void updateEquipment(int equipmentId, int seenVersion,
                                ResourceStatus newStatus, Integer newStationId) {
        EquipmentEditRequest changes = new EquipmentEditRequest(newStatus, newStationId, null);
        request(MessageType.UPDATE_RESOURCE, new EquipmentUpdatesPayload(equipmentId, seenVersion, changes));
    }

    // ---------------- Answers from the server ----------------

    @Override
    protected void handleResponse(MessageEnvelope response) {
        ResourceUpdateListener l = listener;
        if (l == null) {
            return;
        }
        if (!response.isOk()) {
            if (response.getStatus() == ResponseStatus.CONFLICT) {
                // Lost the race: tell the user, then reload so the table shows the real DB state
                l.onConflict(response.getErrorMessage());
                getEquipmentPool();
            } else {
                l.onError(response.getErrorMessage());
            }
            return;
        }
        if (response.isAction(MessageType.GET_RESOURCES)) {
            l.onEquipmentLoaded(toEquipmentList(response.getPayload()));
        } else if (response.isAction(MessageType.UPDATE_RESOURCE)
                && response.getPayload() instanceof Equipment fresh) {
            // Only the client whose update won the lock gets OK
            l.onMyUpdateSucceeded(fresh);
        }
    }

    @Override
    protected void handleError(String text) {
        ResourceUpdateListener l = listener;
        if (l != null) {
            l.onError(text);
        }
    }

    // The server sends a list of Resource; the table shows the Equipment items.
    private List<Equipment> toEquipmentList(Object payload) {
        List<Equipment> result = new ArrayList<>();
        if (payload instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Equipment equipment) {
                    result.add(equipment);
                }
            }
        }
        return result;
    }
}
