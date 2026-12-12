package testclient;

import client.control.ClientLoginController;
import client.control.ClientResourceController;
import client.control.CrisisSyncClient;
import client.control.ResourceUpdateListener;
import common.entity.Equipment;
import common.entity.ResourceStatus;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

// Automatic Race Condition test (no screens).
// Connects 3 clients to a RUNNING server, makes sure the item is AVAILABLE,
// then all 3 try to reserve it at exactly the same moment (for stations 2, 3, 4).
// Expected: exactly 1 winner, 2 conflicts, and all 3 clients see the same final state.
//
// Run: start ServerApplication first, then run this main.
// Arguments (optional): <server IP> <port> <equipment id>   default: 127.0.0.1 5555 101
public class RaceConditionTest {

    // Records what one client heard from the server.
    static class ClientProbe implements ResourceUpdateListener {
        final String name;
        final CountDownLatch loaded = new CountDownLatch(1);
        final CountDownLatch answered = new CountDownLatch(1);
        final AtomicReference<String> result = new AtomicReference<>("NO ANSWER");
        final AtomicReference<Equipment> lastSeen = new AtomicReference<>();
        final int itemId;

        ClientProbe(String name, int itemId) {
            this.name = name;
            this.itemId = itemId;
        }

        @Override public void onEquipmentLoaded(List<Equipment> equipment) {
            equipment.stream().filter(e -> e.getResourceId() == itemId).findFirst().ifPresent(lastSeen::set);
            loaded.countDown();
        }
        @Override public void onMyUpdateSucceeded(Equipment fresh) {
            lastSeen.set(fresh);
            result.set("SUCCESS (won the lock)");
            answered.countDown();
        }
        @Override public void onResourceUpdated(Equipment fresh) {
            if (fresh.getResourceId() == itemId) lastSeen.set(fresh);
        }
        @Override public void onConflict(String text) {
            result.set("CONFLICT");
            answered.countDown();
        }
        @Override public void onError(String text) {
            result.set("ERROR: " + text);
            answered.countDown();
        }
    }

    public static void main(String[] args) throws Exception {
        String host = args.length > 0 ? args[0] : "127.0.0.1";
        String port = args.length > 1 ? args[1] : "5555";
        int itemId = args.length > 2 ? Integer.parseInt(args[2]) : 101;

        System.out.println("=== Race Condition test: 3 clients reserve equipment " + itemId
                + " at the same moment (server " + host + ":" + port + ") ===");

        // 1. Connect 3 clients and load the table in each
        ClientLoginController[] logins = new ClientLoginController[3];
        ClientResourceController[] controllers = new ClientResourceController[3];
        ClientProbe[] probes = new ClientProbe[3];
        for (int i = 0; i < 3; i++) {
            logins[i] = new ClientLoginController();
            CrisisSyncClient client = logins[i].connect(host, port);
            probes[i] = new ClientProbe("Client " + (i + 1), itemId);
            controllers[i] = new ClientResourceController(client);
            controllers[i].setListener(probes[i]);
            controllers[i].getEquipmentPool();
        }
        for (ClientProbe p : probes) {
            if (!p.loaded.await(5, TimeUnit.SECONDS) || p.lastSeen.get() == null) {
                System.out.println("FAIL: " + p.name + " could not load equipment " + itemId);
                shutdown(logins);
                return;
            }
        }

        // 2. Make sure the item starts as AVAILABLE (so the test can run again and again)
        Equipment start = probes[0].lastSeen.get();
        if (start.getStatus() != ResourceStatus.AVAILABLE) {
            System.out.println("Preparing: setting " + itemId + " back to AVAILABLE (it was " + start.getStatus() + ")");
            ClientProbe prep = new ClientProbe("prep", itemId);
            controllers[0].setListener(prep);
            controllers[0].updateEquipment(itemId, start.getVersion(), ResourceStatus.AVAILABLE, null);
            prep.answered.await(5, TimeUnit.SECONDS);
            if (prep.lastSeen.get() == null || prep.lastSeen.get().getStatus() != ResourceStatus.AVAILABLE) {
                System.out.println("FAIL: could not set " + itemId + " back to AVAILABLE (" + prep.result.get() + ")");
                shutdown(logins);
                return;
            }
            probes[0].lastSeen.set(prep.lastSeen.get());
            controllers[0].setListener(probes[0]);
            Thread.sleep(500);   // let the broadcast reach the other 2 clients
        }

        // 3. All 3 see the same version -> release them at the same instant
        int seenVersion = probes[0].lastSeen.get().getVersion();
        System.out.println("All 3 clients see " + itemId + " = AVAILABLE, version " + seenVersion);
        CountDownLatch go = new CountDownLatch(1);
        for (int i = 0; i < 3; i++) {
            final int k = i;
            new Thread(() -> {
                try { go.await(); } catch (InterruptedException ignored) { }
                controllers[k].updateEquipment(itemId, seenVersion, ResourceStatus.RESERVED, k + 2);
            }).start();
        }
        go.countDown();

        // 4. Collect the answers
        for (ClientProbe p : probes) {
            p.answered.await(5, TimeUnit.SECONDS);
        }
        Thread.sleep(800);   // let the broadcast and the conflict reloads arrive

        int winners = 0;
        int conflicts = 0;
        String finalState = null;
        boolean sameState = true;
        for (ClientProbe p : probes) {
            Equipment e = p.lastSeen.get();
            String state = e.getStatus() + ", station " + e.getCurrentStationId() + ", version " + e.getVersion();
            System.out.println(p.name + ": " + p.result.get() + "  -> now sees " + state);
            if (p.result.get().startsWith("SUCCESS")) winners++;
            if (p.result.get().equals("CONFLICT")) conflicts++;
            if (finalState == null) finalState = state;
            else if (!finalState.equals(state)) sameState = false;
        }

        boolean pass = winners == 1 && conflicts == 2 && sameState;
        System.out.println("Winners: " + winners + ", conflicts: " + conflicts
                + ", all clients see the same state: " + sameState);
        System.out.println(pass ? "RESULT: PASS" : "RESULT: FAIL");

        shutdown(logins);
    }

    private static void shutdown(ClientLoginController[] logins) {
        for (ClientLoginController login : logins) {
            if (login != null) login.logout();
        }
    }
}
