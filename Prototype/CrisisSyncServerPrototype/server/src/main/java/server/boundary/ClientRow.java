package server.boundary;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Represents a single client row in the Server Monitor TableView.
 * Uses JavaFX StringProperty fields so the UI updates automatically
 * whenever a client's status or host name changes.
 * Each row is identified by the connection's client id (#1, #2...), so several
 * clients running on the same computer (same IP) still get their own row.
 */
public class ClientRow {
    private int clientId;
    private final StringProperty clientLabel;
    private final StringProperty ip;
    private final StringProperty hostName;
    private final StringProperty status;

    public ClientRow(int clientId, String ip, String hostName, String status) {
        this.clientId = clientId;
        this.clientLabel = new SimpleStringProperty("#" + clientId);
        this.ip = new SimpleStringProperty(ip);
        this.hostName = new SimpleStringProperty(hostName);
        this.status = new SimpleStringProperty(status);
    }

    public int getClientId() {
        return clientId;
    }

    // Used when a client reconnects from the same computer: the old row gets the new id.
    public void setClientId(int clientId) {
        this.clientId = clientId;
        this.clientLabel.set("#" + clientId);
    }

    public StringProperty clientLabelProperty() {
        return clientLabel;
    }

    public String getIp() {
        return ip.get();
    }

    public StringProperty ipProperty() {
        return ip;
    }

    public String getHostName() {
        return hostName.get();
    }

    public void setHostName(String hostName) {
        this.hostName.set(hostName);
    }

    public StringProperty hostNameProperty() {
        return hostName;
    }

    public String getStatus() {
        return status.get();
    }

    public void setStatus(String status) {
        this.status.set(status);
    }

    public StringProperty statusProperty() {
        return status;
    }
}
