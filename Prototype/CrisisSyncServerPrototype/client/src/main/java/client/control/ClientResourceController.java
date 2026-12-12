package client.control;

import common.entity.Equipment;
import common.entity.ResourceStatus;
import common.protocol.EquipmentEditRequest;
import common.protocol.EquipmentUpdatesPayload;
import common.protocol.Message;
import common.protocol.MessageType;

import java.util.ArrayList;
import java.util.List;

// Client side of resource management (the equipment table).
// The screen calls getEquipmentPool() and updateEquipment(...); this controller builds
// the Message, sends it through CrisisSyncClient, and reports the server's answer
// back to the screen through ResourceUpdateListener.
public class ClientResourceController extends ClientControl {

    private volatile ResourceUpdateListener listener;

    public ClientResourceController(CrisisSyncClient client) {
        super(client);
    }

    // The screen registers itself to receive the answers.
    public void setListener(ResourceUpdateListener listener) {
        this.listener = listener;
    }

    // ---------------- Requests (called by the screen) ----------------

    // READ: asks the server for the full equipment table.
    public void getEquipmentPool() {
        send(new Message(MessageType.GET_RESOURCES, null));
    }

    // WRITE: asks the server to update one item. seenVersion is the version the user
    // saw in the table - the server's optimistic lock uses it to detect a race.
    // Pass null for a field that does not change.
    public void updateEquipment(int equipmentId, int seenVersion,
                                ResourceStatus newStatus, Integer newStationId) {
        EquipmentEditRequest changes = new EquipmentEditRequest(newStatus, newStationId, null);
        EquipmentUpdatesPayload payload = new EquipmentUpdatesPayload(equipmentId, seenVersion, changes);
        send(new Message(MessageType.UPDATE_RESOURCE, payload));
    }

    // ---------------- Answers from the server ----------------

    @Override
    public void handleResponse(Message message) {
        ResourceUpdateListener l = listener;
        if (l == null || message.getType() == null) {
            return;
        }
        switch (message.getType()) {
            case GET_RESOURCES -> l.onEquipmentLoaded(toEquipmentList(message.getPayload()));

            // Personal confirmation: only the client whose update won gets this
            case UPDATE_RESOURCE -> {
                if (message.getPayload() instanceof Equipment fresh) {
                    l.onMyUpdateSucceeded(fresh);
                }
            }

            // Broadcast to every client after any successful update (live sync)
            case RESOURCE_UPDATED -> {
                if (message.getPayload() instanceof Equipment fresh) {
                    l.onResourceUpdated(fresh);
                }
            }

            // Lost the race: tell the user, then reload so the table shows the real DB state
            case CONFLICT -> {
                l.onConflict(String.valueOf(message.getPayload()));
                getEquipmentPool();
            }

            case ERROR -> l.onError(String.valueOf(message.getPayload()));

            default -> {
                // other message types belong to other controllers
            }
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
