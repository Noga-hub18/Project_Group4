package client.control;

import il.ac.braude.ocsfplus.client.EnhancedClient;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

// The client's single connection to the CrisisSync server, built on OCSF+ (braude-ocsf-plus):
//   Layer 1 - AbstractClient (socket and reader thread),
//   Layer 2 - EnhancedClient (sendRequest -> CompletableFuture, onPush listeners),
//   this class - the CrisisSync connection shared by all the client controllers.
// The controllers send requests with sendRequest(action, payload) and register for live
// updates with onPush(action, listener) - Observer pattern. One instance per client program.
public class CrisisSyncClient extends EnhancedClient {

    // Every controller that wants to know when the connection is lost.
    private final List<Consumer<String>> disconnectListeners = new CopyOnWriteArrayList<>();

    // True while we close the connection ourselves (logout / window closed),
    // so it is not reported to the controllers as "connection lost".
    private volatile boolean closingOnPurpose = false;

    // Creates the client for the given server address. The address comes from the
    // login screen - it is never hard-coded.
    public CrisisSyncClient(String host, int port) {
        super(host, port);
        setOnDisconnected(this::notifyConnectionLost);
    }

    // Closes the connection on purpose (not reported as an error).
    @Override
    public void disconnect() {
        closingOnPurpose = true;
        super.disconnect();
    }

    // Registers a controller to hear when the connection to the server is lost.
    public void addDisconnectListener(Consumer<String> listener) {
        disconnectListeners.add(listener);
    }

    public void removeDisconnectListener(Consumer<String> listener) {
        disconnectListeners.remove(listener);
    }

    private void notifyConnectionLost(String reason) {
        if (closingOnPurpose) {
            return;
        }
        for (Consumer<String> listener : disconnectListeners) {
            listener.accept("Connection to the server was lost (" + reason + ")");
        }
    }
}
