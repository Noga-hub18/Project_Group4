package client.control;

import common.protocol.Message;

// Anything that wants to hear from the server registers with CrisisSyncClient
// through this interface (Observer pattern). The client controllers implement it.
// Note: both methods are called on the OCSF network thread, not the JavaFX thread.
public interface ServerMessageListener {

    // A message arrived from the server (an answer or a broadcast).
    void onServerMessage(Message message);

    // The connection to the server was lost (the server stopped or the network failed).
    void onConnectionLost(String reason);
}
