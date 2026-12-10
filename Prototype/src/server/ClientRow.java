package server;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Represents a single client row in the Server Monitor TableView.
 * Uses JavaFX StringProperty fields so the UI updates automatically
 * whenever a client's status or host name changes.
 */
public class ClientRow {
    private final StringProperty ip;
    private final StringProperty hostName;
    private final StringProperty status;

    public ClientRow(String ip, String hostName, String status) {
        this.ip = new SimpleStringProperty(ip);
        this.hostName = new SimpleStringProperty(hostName);
        this.status = new SimpleStringProperty(status);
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