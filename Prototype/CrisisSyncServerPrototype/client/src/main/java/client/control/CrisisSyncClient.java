package client.control;

import common.protocol.Message;
import ocsf.client.AbstractClient;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

// The client's single connection to the CrisisSync server (OCSF).
// It is the only client class that touches the network:
//  - send(...) sends a Message to the server,
//  - every message from the server is passed to all registered listeners
//    (the client controllers), so they can react - Observer pattern.
// One instance per running client program, shared by all client controllers.
public class CrisisSyncClient extends AbstractClient {

    private final List<ServerMessageListener> listeners = new CopyOnWriteArrayList<>();

    // True while we close the connection ourselves (logout / window closed),
    // so it is not reported as "connection lost".
    private volatile boolean closingOnPurpose = false;

    // Creates the client for the given server address. The address comes from the
    // login screen - it is never hard-coded.
    public CrisisSyncClient(String host, int port) {
        super(host, port);
    }

    // Opens the connection to the server. Throws if the server cannot be reached.
    public void connect() throws IOException {
        closingOnPurpose = false;
        openConnection();
    }

    // Closes the connection on purpose (not reported as an error).
    public void disconnect() {
        closingOnPurpose = true;
        try {
            closeConnection();
        } catch (IOException ignored) {
            // the connection is closing anyway
        }
    }

    // Sends one request to the server.
    public void send(Message message) throws IOException {
        sendToServer(message);
    }

    // Registers a listener (a client controller) to hear every server message.
    public void addListener(ServerMessageListener listener) {
        listeners.add(listener);
    }

    public void removeListener(ServerMessageListener listener) {
        listeners.remove(listener);
    }

    // ---------------- OCSF hooks (called on the network thread) ----------------

    @Override
    protected void handleMessageFromServer(Object msg) {
        if (msg instanceof Message message) {
            for (ServerMessageListener listener : listeners) {
                listener.onServerMessage(message);
            }
        }
    }

    // The server closed the connection (or we did).
    @Override
    protected void connectionClosed() {
        if (!closingOnPurpose) {
            notifyConnectionLost("The server closed the connection");
        }
    }

    // The connection broke unexpectedly.
    @Override
    protected void connectionException(Exception exception) {
        notifyConnectionLost("Connection to the server was lost: " + exception.getMessage());
    }

    private void notifyConnectionLost(String reason) {
        for (ServerMessageListener listener : listeners) {
            listener.onConnectionLost(reason);
        }
    }
}
