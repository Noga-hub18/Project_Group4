package server.control;

import common.entity.Equipment;
import common.protocol.EquipmentUpdatesPayload;
import common.protocol.MessageType;
import il.ac.braude.ocsfplus.protocol.MessageEnvelope;
import il.ac.braude.ocsfplus.protocol.ResponseStatus;
import il.ac.braude.ocsfplus.server.EnhancedServer;
import ocsf.server.ConnectionToClient;
import server.boundary.ServerEventListener;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

// The central CrisisSync server, built on OCSF+ (braude-ocsf-plus):
//   Layer 1 - AbstractServer (sockets, one thread per client),
//   Layer 2 - EnhancedServer (MessageEnvelope, a handler per action, ClientSessionManager),
//   this class - the CrisisSync handlers.
// Every action has its own handler (registerHandler), which calls the business-logic controller.
// After a successful update it sends RESOURCE_UPDATED to ALL clients with sendToAllClients (live sync), so every
// screen refreshes without pressing Refresh. It also reports connects, disconnects and every
// request to the server monitor. Each client is served on its own thread, so requests run in
// parallel; the optimistic lock in ResourceDAO decides who wins a race.
public class CrisisSyncServer extends EnhancedServer {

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

    private final ResourceManagerController resourceManager = new ResourceManagerController();
    private final ServerEventListener monitor;

    // Creates the server on the given port. The monitor receives the live events.
    public CrisisSyncServer(int port, ServerEventListener monitor) {
        super(port);
        this.monitor = monitor;
        registerHandlers();
    }

    // ---------------- Handlers (one per action) ----------------

    private void registerHandlers() {
        registerHandler(MessageType.GET_RESOURCES, this::handleGetResources);
        registerHandler(MessageType.UPDATE_RESOURCE, this::handleUpdateResource);
    }

    // READ: the whole equipment table.
    private MessageEnvelope handleGetResources(MessageEnvelope request, ConnectionToClient client) {
        MessageEnvelope answer = resourceManager.getAllResources(request);
        if (answer.isOk()) {
            int rows = (answer.getPayload() instanceof List<?> list) ? list.size() : 0;
            log("READ  | " + describe(client) + " | SELECT ... FROM Equipment -> " + rows + " rows");
        } else {
            log("ERROR | " + describe(client) + " | GET_RESOURCES | " + answer.getErrorMessage());
        }
        return answer;
    }

    // WRITE: update one item. Only the winner of a race gets OK; the others get CONFLICT.
    // Reserving an item that is not Available is REJECTED (BAD_REQUEST), not a conflict.
    // On success every client (the winner too) gets a RESOURCE_UPDATED push.
    private MessageEnvelope handleUpdateResource(MessageEnvelope request, ConnectionToClient client) {
        MessageEnvelope answer = resourceManager.updateResource(request);
        String who = describe(client);

        if (answer.isOk()) {
            // Live sync: send the fresh item to every connected client (OCSF sendToAllClients)
            sendToAllClients(MessageEnvelope.push(MessageType.RESOURCE_UPDATED, answer.getPayload()));
            int sent = getNumberOfClients();
            String item = (answer.getPayload() instanceof Equipment e)
                    ? "equipment " + e.getResourceId() + " -> " + e.getStatus()
                      + ", station " + e.getCurrentStationId() + ", version " + e.getVersion()
                    : "equipment";
            log("WRITE | " + who + " | UPDATE won the lock: " + item + " | broadcast to " + sent + " clients");
        } else if (answer.getStatus() == ResponseStatus.CONFLICT) {
            log("BLOCKED | " + who + " | " + describeTarget(request)
                    + " conflict: another client updated it first (stale version)");
        } else if (answer.getStatus() == ResponseStatus.BAD_REQUEST) {
            log("REJECTED | " + who + " | " + describeTarget(request) + " | " + answer.getErrorMessage());
        } else {
            log("ERROR | " + who + " | UPDATE_RESOURCE | " + answer.getErrorMessage());
        }
        return answer;
    }

    // ---------------- Connections (OCSF+ hooks) ----------------

    // A client connected: remember its IP and host name, give it a number, show it as CONNECTED.
    @Override
    protected void onClientConnected(String sessionId, ConnectionToClient client) {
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

    // A client left - closed normally or the connection broke. Shows it as DISCONNECTED.
    @Override
    protected synchronized void onClientDisconnected(String sessionId, ConnectionToClient client, String reason) {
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

    @Override
    protected void serverStarted() {
        log("Server started, listening on port " + getPort());
    }

    @Override
    protected void serverStopped() {
        log("Server stopped listening");
    }

    // ---------------- Helpers ----------------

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

    // Which item an update request was about, e.g. "equipment 101 (seen version 1)".
    private String describeTarget(MessageEnvelope request) {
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
