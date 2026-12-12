package client.control;

import common.protocol.Message;

import java.io.IOException;

// Base class of every client controller (ClientResourceController, and later
// ClientEventController, ClientTaskController...). It holds the shared connection,
// sends requests for its subclass, and passes every server message to handleResponse().
// Screens never send messages themselves: they call a controller method.
public abstract class ClientControl implements ServerMessageListener {

    protected final CrisisSyncClient client;

    protected ClientControl(CrisisSyncClient client) {
        this.client = client;
        client.addListener(this);
    }

    // Each controller reacts only to the message types it is responsible for.
    public abstract void handleResponse(Message message);

    // Called when the request could not be sent or the connection was lost.
    protected abstract void handleError(String text);

    // Sends a request; a sending failure is reported through handleError().
    protected void send(Message request) {
        try {
            client.send(request);
        } catch (IOException e) {
            handleError("Could not send the request to the server: " + e.getMessage());
        }
    }

    @Override
    public void onServerMessage(Message message) {
        handleResponse(message);
    }

    @Override
    public void onConnectionLost(String reason) {
        handleError(reason);
    }

    // Stops listening (for example, when its screen is closed).
    public void detach() {
        client.removeListener(this);
    }
}
