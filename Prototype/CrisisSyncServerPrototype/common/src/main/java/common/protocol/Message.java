package common.protocol;

import java.io.Serializable;

// Every message between client and server: a type and a payload.
// The type says what the message is; the payload carries its data.
public class Message implements Serializable {

    private static final long serialVersionUID = 1L;

    private final MessageType type;
    private final Object payload;

    // Creates a message with its type and data (payload can be null).
    public Message(MessageType type, Object payload) {
        this.type = type;
        this.payload = payload;
    }

    // Returns the kind of message.
    public MessageType getType() {
        return type;
    }

    // Returns the data. The receiver checks the type first, then casts,
    // e.g. (EquipmentUpdatePayload) message.getPayload().
    public Object getPayload() {
        return payload;
    }
}