package server.control;

import common.protocol.EquipmentUpdatesPayload;
import common.protocol.Message;
import common.protocol.MessageType;

// Gets every message that reached the server, opens its payload,
// and passes the data to the right controller by the message type.
// Returns the controller's answer; it does not send anything.
public class RequestRouter {

    private final ResourceManagerController resourceManager = new ResourceManagerController();

    // Chooses the controller by the message type and returns its answer.
    public Message route(Message msg) {
        if (msg == null) {
            return new Message(MessageType.ERROR, "Received an empty message (null)");
        }
        if (msg.getType() == null) {
            return new Message(MessageType.ERROR, "Received a message without a type");
        }

        switch (msg.getType()) {

            case GET_RESOURCES:
                return resourceManager.getAllResources();

            case UPDATE_RESOURCE:
                if (!(msg.getPayload() instanceof EquipmentUpdatesPayload payload)) {
                    return new Message(MessageType.ERROR,
                            "UPDATE_RESOURCE needs an EquipmentUpdatePayload");
                }
                return resourceManager.updateResource(payload.getEquipmentId(),
                        payload.getSeenVersion(),
                        payload.getChanges());

            // All the other message types belong to the full system, not the prototype.
            default:
                return new Message(MessageType.ERROR,
                        "Message type " + msg.getType() + " is not supported yet");
        }
    }
}