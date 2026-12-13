package server.control;

import common.entity.Equipment;
import common.protocol.EquipmentUpdatesPayload;
import common.protocol.Message;
import common.protocol.MessageType;
import ocsf.server.AbstractServer;
import server.boundary.ServerEventListener;
import ocsf.server.ConnectionToClient;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

// The central CrisisSync server (OCSF). It is the only place that talks to the network:
//  - receives every Message from a client,
//  - passes it to the RequestRouter, which returns the answer,
//  - sends the answer back, and broadcasts every successful update to ALL clients
//    (sendToAllClients), so every screen refreshes without pressing Refresh.
// It also reports connects, disconnects and every request to the server monitor.
// Each client is served on its own OCSF thread, so requests really run in parallel;
// the optimistic lock in ResourceDAO decides who wins a race.
public class CrisisSyncServer extends AbstractServer {

    public static final int DEFAULT_PORT = 5555;

    // Keys for the data saved on each connection (the socket is gone after a disconnect).
    private static final String INFO_ID = "id";
    private static final String INFO_IP = "ip";
    private static final String INFO_HOST = "host";

    // Client numbers (Client #1, #2...). Every connected client has its own number, even on
    // the same IP. When a computer reconnects, it gets its old number back: the numbers of
    // disconnected clients are kept per IP and reused (lowest first).
    private int nextClientId = 1;
    private final Map<String, TreeSet<Integer>> freeIdsByIp = new HashMap<>();

    private final RequestRouter router;
    private final ServerEventListener monitor;

    // Creates the server on the given port. The monitor receives the live events.
    public CrisisSyncServer(int port, ServerEventListener monitor) {
        super(port);
        this.router = new RequestRouter();
        this.monitor = monitor;
    }

    // ---------------- Requests ----------------

    // Called by OCSF (on the client's own thread) for every message that arrives.
    @Override
    protected void handleMessageFromClient(Object msg, ConnectionToClient client) {
        String who = describe(client);

        if (!(msg instanceof Message request)) {
            log("ERROR: " + who + " sent an object that is not a Message");
            reply(client, new Message(MessageType.ERROR, "Unknown message format"));
            return;
        }

        Message answer;
        try {
            answer = router.route(request);
        } catch (RuntimeException e) {
            // Never let one bad request kill the client's connection thread.
            answer = new Message(MessageType.ERROR, "Server error: " + e.getMessage());
        }

        logRequest(who, request, answer);

        // A successful update: the sender gets a personal confirmation (same type as its
        // request, so only the winner shows "success"), then EVERY client gets the
        // RESOURCE_UPDATED broadcast (live sync). Any other answer goes only to the sender.
        if (answer.getType() == MessageType.RESOURCE_UPDATED) {
            reply(client, new Message(MessageType.UPDATE_RESOURCE, answer.getPayload()));
            sendToAllClients(answer);
        } else {
            reply(client, answer);
        }
    }

    // ---------------- Connections ----------------

    // A client connected: remember its IP and host name, then show it as CONNECTED.
    @Override
    protected void clientConnected(ConnectionToClient client) {
        String ip = "unknown";
        String host = "unknown";
        if (client.getInetAddress() != null) {
            ip = client.getInetAddress().getHostAddress();
            host = client.getInetAddress().getHostName();
        }
        int id = takeClientId(ip);
        client.setInfo(INFO_ID, id);
        client.setInfo(INFO_IP, ip);
        client.setInfo(INFO_HOST, host);

        log("CONNECTED: " + describe(client));
        if (monitor != null) {
            monitor.showClientConnected(id, ip, host);
        }
    }

    // The client closed its connection normally.
    @Override
    protected synchronized void clientDisconnected(ConnectionToClient client) {
        markDisconnected(client);
    }

    // The connection broke (for example, the client window was closed abruptly).
    @Override
    protected synchronized void clientException(ConnectionToClient client, Throwable exception) {
        markDisconnected(client);
    }

    @Override
    protected void serverStarted() {
        log("Server started, listening on port " + getPort());
    }

    @Override
    protected void serverStopped() {
        log("Server stopped listening");
    }

    // ---------------- Helpers ----------------

    // Shows the client as DISCONNECTED, using the data saved when it connected.
    private void markDisconnected(ConnectionToClient client) {
        Object id = client.getInfo(INFO_ID);
        if (id == null) {
            return;   // already reported
        }
        String who = describe(client);
        client.setInfo(INFO_ID, null);   // report each disconnect only once
        releaseClientId((String) client.getInfo(INFO_IP), (Integer) id);
        log("DISCONNECTED: " + who);
        if (monitor != null) {
            monitor.showClientDisconnected((Integer) id);
        }
    }

    // Gives a connecting client its old number if this IP has a free one, else a new number.
    private synchronized int takeClientId(String ip) {
        TreeSet<Integer> free = freeIdsByIp.get(ip);
        if (free != null && !free.isEmpty()) {
            return free.pollFirst();
        }
        return nextClientId++;
    }

    // Keeps the number of a disconnected client, so the same IP gets it back on reconnect.
    private synchronized void releaseClientId(String ip, int id) {
        freeIdsByIp.computeIfAbsent(ip, k -> new TreeSet<>()).add(id);
    }

    // Sends an answer to one client. If it already left, there is nobody to answer.
    private void reply(ConnectionToClient client, Message answer) {
        try {
            client.sendToClient(answer);
        } catch (IOException e) {
            log("Could not answer " + describe(client) + ": " + e.getMessage());
        }
    }

    // Writes one clear line per request to the Concurrency & Audit Log.
    private void logRequest(String who, Message request, Message answer) {
        switch (answer.getType()) {
            case GET_RESOURCES -> {
                int rows = (answer.getPayload() instanceof List<?> list) ? list.size() : 0;
                log("READ  | " + who + " | SELECT * FROM Equipment -> " + rows + " rows");
            }
            case RESOURCE_UPDATED -> {
                String item = (answer.getPayload() instanceof Equipment e)
                        ? "equipment " + e.getResourceId() + " -> " + e.getStatus()
                          + ", station " + e.getCurrentStationId() + ", version " + e.getVersion()
                        : "equipment";
                log("WRITE | " + who + " | UPDATE won the lock: " + item
                        + " | broadcast to " + getNumberOfClients() + " clients");
            }
            case CONFLICT -> log("BLOCKED | " + who + " | " + describeTarget(request)
                    + " conflict: another client updated it first (stale version)");
            default -> log(answer.getType() + " | " + who + " | " + request.getType()
                    + (answer.getPayload() != null ? " | " + answer.getPayload() : ""));
        }
    }

    // Which item an update request was about, e.g. "equipment 101 (seen version 1)".
    private String describeTarget(Message request) {
        if (request.getPayload() instanceof EquipmentUpdatesPayload p) {
            return "equipment " + p.getEquipmentId() + " (seen version " + p.getSeenVersion() + ")";
        }
        return "request";
    }

    // "Client #2 host (ip)" for the log, from the data saved at connect time.
    private String describe(ConnectionToClient client) {
        return "Client #" + client.getInfo(INFO_ID) + " " + client.getInfo(INFO_HOST)
                + " (" + client.getInfo(INFO_IP) + ")";
    }

    private void log(String line) {
        if (monitor != null) {
            monitor.appendLog(line);
        } else {
            System.out.println(line);
        }
    }
}
