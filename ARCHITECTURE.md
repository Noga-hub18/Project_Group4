# SYSTEM ARCHITECTURE — CrisisSync (Group 4)

**Course:** 61756 — Engineering Methods for Software Systems Development  
**System:** CrisisSync  
**Group Number:** Group 4  
**Tech Stack:** BellSoft Liberica Full JDK 25 LTS, JavaFX, OCSF+ (`braude-ocsf-plus`), MySQL (JDBC), Visual Paradigm 18.1

---

## 1. Group Details & Team Responsibilities

| Full Name            | ID Number | College Email                   | SCRUM Role        | Primary System Responsibility                                                                                                                          |
|:---------------------|:----------|:--------------------------------|:------------------|:-------------------------------------------------------------------------------------------------------------------------------------------------------|
| **Noga Feldman**     | 212146740 | noga.feldman@e.braude.ac.il     | **Product Owner** | Activity & Sequence modeling, Server connection integration, Server Monitor UI (`ServerMonitorScreen`), project documentation, and Git synchronization |
| **Oriyan Eliguev**   | 325424166 | oriyan.eliguev@e.braude.ac.il   | **Scrum Master**  | Activity & Sequence modeling, Client JavaFX UI (`LogisticsOfficerScreen`), and Client UI-to-Core integration                                           |
| **Mohammad Nawatha** | 325218477 | mohammad.nawatha@e.braude.ac.il | Development Team  | Class & Package modeling, Client core logic, communication protocol (`common.protocol`), and OCSF+ networking verification                             |
| **Saed Khatib**      | 324919166 | saed.khatib@e.braude.ac.il      | Development Team  | Class & Package modeling (including Strategy Pattern), Client core logic, OCSF+ communication & Broadcast verification, and system testing             |
| **Ilya Kaganovsky**  | 320533490 | ilya.kaganvski@e.braude.ac.il   | Development Team  | Class & Package modeling, Server core logic, MySQL database schema, DAO layer (`ResourceDAO`), and Race Condition prevention (Optimistic Locking)      |

---

## 2. UML 2.5 System Diagrams (ECB Architecture)

CrisisSync is designed following the **Entity-Control-Boundary (ECB)** architectural pattern over a distributed Client-Server topology (**1 Central Server + 3 Concurrent Clients**):

* **Strict Layer Separation:** `<<boundary>>` classes (JavaFX UI screens) communicate exclusively with `<<control>>` classes and never directly access `<<entity>>` models or the database layer.
* **Single Source of Truth:** Only the central server holds MySQL credentials and executes SQL queries through the dedicated DAO layer (`server.dao`); clients communicate strictly via serializable OCSF+ envelopes (`MessageEnvelope`) and protocol actions (`common.protocol.MessageType`).
* **Acyclic Package Structure:** Dependencies flow cleanly across `client`, `common`, and `server` packages without circular dependencies.

### 2.1 Activity Diagrams

#### Process 1: Resource Package Reservation & Release
![Activity Diagram - Resource Package Reservation](Diagrams/assignment2/Project_diagrams/activity_reserve_resources.png)

#### Process 2: SLA Compliance Report Generation & Viewing
![Activity Diagram - SLA Report Generation](Diagrams/assignment2/Project_diagrams/activity_sla_report.png)

---

### 2.2 ECB Class Diagram
![ECB Class Diagram](Diagrams/assignment2/Project_diagrams/CrisisSync%20Class%20Diagram.png)

---

### 2.3 ECB Sequence Diagrams

#### Sequence 1: Resource Package Reservation (Including Race Condition `alt` Blocks)
![Sequence Diagram - Resource Reservation and Race Condition](Diagrams/assignment2/Project_diagrams/crisisSync_sequence_reserve_resources.png)

#### Sequence 2: SLA Compliance Report Generation & Viewing
![Sequence Diagram - SLA Reports](Diagrams/assignment2/Project_diagrams/crisisSync_Sequence_Reports.png)

---

### 2.4 Package Diagram
![Package Diagram - Layered Architecture](Diagrams/assignment2/Project_diagrams/Package%20Diagram%20CrisisSync.png)

---

## 3. Design Pattern: Strategy Pattern

### Why Strategy Pattern
According to `REQ-93`–`REQ-98`, Dispatchers can run automatic resource allocation based on a chosen criterion, and the system must support adding new criteria later without modifying existing code. We chose the **Strategy Pattern** (behavioral) to separate the resource selection algorithm from the allocation manager so strategies can be swapped at runtime.

### Structure in the ECB Model
* **Context (`TaskResourceAllocationManager`):** Runs the allocation flow and delegates candidate selection to an `AllocationStrategy` chosen according to the Dispatcher's criterion.
* **Strategy (`AllocationStrategy`):** Common interface defining how candidate resources are selected and ranked.
* **Concrete Strategies (interchangeable):**
  * `NearestLocationStrategy`: prioritizes available resources closest to the event location.
  * `FastestAvailabilityStrategy`: prioritizes available resources with the shortest deployment time.

### Key Principles & Behavior
* **Open/Closed Principle (Extensibility):** Adding a new allocation criterion requires only creating one new implementation of `AllocationStrategy` (and its corresponding `AllocationCriterion` enum value), without changing `TaskResourceAllocationManager`.
* **Conflict Fallback:** If a candidate resource is claimed by another event at the same time, `TaskResourceAllocationManager` automatically retries the next best candidate from the active strategy, up to 2 times, without requiring the Dispatcher to resubmit the request.

---

## 4. Concurrency Control & Race Condition Prevention (Optimistic Locking)

### Why Optimistic Locking
In the CrisisSync prototype (1 Server + 3 concurrent Clients over OCSF+), multiple Logistics Officers can view and edit the same `Equipment` row at the same time. Without concurrency control, two clients could overwrite each other or reserve the same item twice (`REQ-02`, `REQ-30`, `REQ-35`, `REQ-88`–`REQ-92`).

We chose **Optimistic Locking** using a `version` column (`INT NOT NULL DEFAULT 1`) in `crisissync_proto.Equipment`. Instead of locking rows while users are viewing the table (`REQ-99`), the server checks the row version atomically inside a single `UPDATE` query in `ResourceDAO.edit(...)`.

### Step-by-Step Flow
1. **Load data with version:** When the screen opens (`setController`) or the user clicks Refresh (`onViewEquipmentPoolClicked`), `ClientResourceController.getEquipmentPool()` sends a `MessageEnvelope` request with `MessageType.GET_RESOURCES`. `CrisisSyncServer.handleGetResources(...)` delegates to `ResourceManagerController.getAllResources(request)`, which reads the table from MySQL via `ResourceDAO.findAll()` (including each item's `version`), wraps the result with `MessageEnvelope.serializableList(...)`, and returns `ResponseStatus.OK` to `LogisticsOfficerScreen.onEquipmentLoaded(...)` via `ResourceUpdateListener`.
2. **Send update request:** When the user edits an item (`onUpdateEquipmentClicked`), `LogisticsOfficerScreen` validates the fields and calls `ClientResourceController.updateEquipment(equipmentId, seenVersion, newStatus, newStationId)`. The controller sends a `MessageEnvelope` request with `MessageType.UPDATE_RESOURCE` and an `EquipmentUpdatesPayload` containing the ID, the `seenVersion` shown in the table, and the `EquipmentEditRequest`.
3. **Dispatch and validate on the server:** `CrisisSyncServer` (extending OCSF+ `EnhancedServer`) dispatches the incoming `MessageEnvelope` directly to its registered per-action handler (`registerHandler(MessageType.UPDATE_RESOURCE, this::handleUpdateResource)`), eliminating the need for a separate router class. `handleUpdateResource(...)` passes the request to `ResourceManagerController.updateResource(request)`, which validates the payload and calls `ResourceDAO.edit(...)`.
4. **Atomic conditional `UPDATE`:** `ResourceDAO.edit(...)` builds a `PreparedStatement` for the non-null fields, updates `last_status_update = NOW()`, and increments `version = version + 1`. MySQL locks the row for the duration of this statement and checks `equipment_id` and `seenVersion` together. If the requested status is `RESERVED`, the query also appends `AND status = 'Available'`:

```sql
-- Generated SQL when reserving an item (newStatus == RESERVED):
UPDATE Equipment
SET status = ?,
    current_station_id = ?,
    last_status_update = NOW(),
    version = version + 1
WHERE equipment_id = ?
  AND version = ?
  AND status = 'Available';
```

Adding `AND status = 'Available'` only for `RESERVED` transitions prevents double-booking and blocks reserving `OutOfService` equipment (`REQ-35`), while still allowing Logistics Officers to return `OutOfService` items to `Available` or change stations under the `version` check.

### Handling the Result (`ps.executeUpdate() == 1`)
* **1 row updated (`ResponseStatus.OK`):** `ResourceManagerController` reloads the updated row with `resourceDAO.findById(equipmentId)` (to get the new `version` and timestamp) and returns `MessageEnvelope.ok(request, fresh)`. `CrisisSyncServer.handleUpdateResource(...)` logs the successful lock acquisition (`WRITE | ... | UPDATE won the lock`), replies with the `OK` envelope to the winning client (`onMyUpdateSucceeded`), and broadcasts `MessageEnvelope.push(MessageType.RESOURCE_UPDATED, fresh)` via `sendToAllClients(...)`. All clients update their table live through the `onPush(MessageType.RESOURCE_UPDATED, ...)` listener (`onResourceUpdated`) using `Platform.runLater` without polling (`REQ-104`, `REQ-105`).
* **0 rows updated (`ResponseStatus.CONFLICT` or `ResponseStatus.BAD_REQUEST`):** `ResourceManagerController.explainFailedUpdate(...)` reloads the row to distinguish between two causes: if another client updated the row first (changing its `version`), it returns `MessageEnvelope.conflict(...)` (`ResponseStatus.CONFLICT`); if the `version` is unchanged but the item is not `Available` when attempting a `RESERVED` transition, it returns `MessageEnvelope.badRequest(...)` (`ResponseStatus.BAD_REQUEST`). No data is overwritten. `CrisisSyncServer` logs the blocked or rejected attempt and returns the status envelope only to the failing client. On `ResponseStatus.CONFLICT`, `ClientResourceController.handleResponse(...)` triggers `LogisticsOfficerScreen.onConflict(...)` (showing a warning `Alert` dialog and status message on the JavaFX thread) and immediately calls `getEquipmentPool()` to sync the table with the database (`REQ-91`, `REQ-92`); on `ResponseStatus.BAD_REQUEST` (or server error), it invokes `LogisticsOfficerScreen.onError(...)` to display the rejection reason on the JavaFX thread.
