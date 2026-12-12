package server.boundary;

// What the server reports about itself while it runs: clients that connect or
// disconnect, and a log line for every request (SELECT, UPDATE, winner, blocked).
// The server monitor screen implements this interface, so the server never
// depends on JavaFX or on a concrete screen class (Observer pattern).
public interface ServerEventListener {

    // A client connected (shown as CONNECTED in the monitor table).
    // clientId is unique per connection, so several clients on the same computer
    // (same IP) still get separate rows.
    void showClientConnected(int clientId, String ip, String host);

    // That client disconnected (its row turns DISCONNECTED in the monitor table).
    void showClientDisconnected(int clientId);

    // One line for the Concurrency & Audit Log.
    void appendLog(String line);
}
