package client.control;

import java.io.IOException;

// Connects the client to the server with the IP and port the user typed in the
// login screen (nothing is hard-coded, so 3 different computers can connect).
// In the prototype "login" means connecting to the server; in the full system a
// username/password login request will be sent here after connecting.
public class ClientLoginController {

    private CrisisSyncClient client;

    // Checks the input, opens the connection and returns it.
    // Throws IllegalArgumentException for bad input and IOException if the
    // server cannot be reached; the screen shows the message.
    public CrisisSyncClient connect(String host, String portText) throws IOException {
        if (host == null || host.isBlank()) {
            throw new IllegalArgumentException("Please enter the server IP address");
        }
        int port;
        try {
            port = Integer.parseInt(portText.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Port must be a number");
        }
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Port must be between 1 and 65535");
        }

        CrisisSyncClient newClient = new CrisisSyncClient(host.trim(), port);
        try {
            newClient.connect();
        } catch (IOException e) {
            throw new IOException("Cannot reach the server at " + host.trim() + ":" + port
                    + " (" + e.getMessage() + ")", e);
        }
        client = newClient;
        return client;
    }

    // Closes the connection (when the user closes the client window).
    public void logout() {
        if (client != null) {
            client.disconnect();
            client = null;
        }
    }

    public CrisisSyncClient getClient() {
        return client;
    }
}
