package client.control;

import common.protocol.MessageType;
import il.ac.braude.ocsfplus.protocol.MessageEnvelope;

import java.io.Serializable;
import java.util.function.Consumer;

// Base class of every client controller (ClientResourceController, and later
// ClientEventController, ClientTaskController...). It holds the shared connection,
// sends requests for its subclass and hands each answer to handleResponse().
// Screens never send messages themselves: they call a controller method.
// Answers and pushes arrive on the OCSF network thread, not the JavaFX thread.
public abstract class ClientControl {

    protected final CrisisSyncClient client;
    private final Consumer<String> disconnectListener = this::handleError;
    private volatile boolean attached = true;

    protected ClientControl(CrisisSyncClient client) {
        this.client = client;
        client.addDisconnectListener(disconnectListener);
    }

    // Each controller reacts to the answers of its own requests.
    protected abstract void handleResponse(MessageEnvelope response);

    // Called when the request could not be sent or the connection was lost.
    protected abstract void handleError(String text);

    // Sends a request (non-blocking). The answer goes to handleResponse(); a failure
    // (could not send, connection lost before the answer) goes to handleError().
    protected void request(MessageType action, Serializable payload) {
        client.sendRequest(action, payload).whenComplete((response, failure) -> {
            if (!attached) {
                return;
            }
            if (failure != null) {
                handleError("Could not complete the request: " + failure.getMessage());
            } else {
                handleResponse(response);
            }
        });
    }

    // Registers for a live update the server pushes to every client (Observer pattern).
    protected void onPush(MessageType action, Consumer<MessageEnvelope> listener) {
        client.onPush(action, push -> {
            if (attached) {
                listener.accept(push);
            }
        });
    }

    // Stops reacting to answers and pushes (for example, when its screen is closed).
    public void detach() {
        attached = false;
        client.removeDisconnectListener(disconnectListener);
    }
}
