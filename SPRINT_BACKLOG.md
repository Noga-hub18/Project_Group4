# SPRINT BACKLOG — CrisisSync (Group 4)

**Course:** 61756 — Engineering Methods for Software Systems Development  
**System:** CrisisSync  
**Group Number:** Group 4

## Team Members

| Full Name        | ID Number | College Email                   |
|:-----------------|:----------|:--------------------------------|
| Noga Feldman     | 212146740 | noga.feldman@e.braude.ac.il     |
| Saed Khatib      | 324919166 | saed.khatib@e.braude.ac.il      |
| Mohammad Nawatha | 325218477 | mohammad.nawatha@e.braude.ac.il |
| Ilya Kaganovsky  | 320533490 | ilya.kaganvski@e.braude.ac.il   |
| Oriyan Eliguev   | 325424166 | oriyan.eliguev@e.braude.ac.il   |

---

## 1. SCRUM Roles & Responsibilities

| Team Member          | SCRUM Role        | Primary System Responsibility                                                                                                                     |
|:---------------------|:------------------|:--------------------------------------------------------------------------------------------------------------------------------------------------|
| **Noga Feldman**     | **Product Owner** | Activity & Sequence modeling, Server connection integration, Server Monitor UI (`ServerMonitorScreen`), documentation, and Git synchronization    |
| **Oriyan Eliguev**   | **Scrum Master**  | Activity & Sequence modeling, Client JavaFX UI (`LogisticsOfficerScreen`), and Client UI-to-Core integration                                      |
| **Mohammad Nawatha** | Development Team  | Class & Package modeling, Client core logic, communication protocol (`common.protocol`), and OCSF+ networking verification                        |
| **Saed Khatib**      | Development Team  | Class & Package modeling (including Strategy Pattern), Client core logic, OCSF+ communication & Broadcast verification, and system testing        |
| **Ilya Kaganovsky**  | Development Team  | Class & Package modeling, Server core logic, MySQL database schema, DAO layer (`ResourceDAO`), and Race Condition prevention (Optimistic Locking) |

---

## 2. Product Backlog (Construction Phase through Assignment 3)

All backlog items are derived from the approved FR/NFR requirements specification from Assignment 1 (`REQ-01` –
`REQ-149`).

| ID        | Backlog Item (User Story / Epic)                                                                                                                                                            | Derived From (Assignment 1 Requirements)                            | Priority | Target Milestone | Status      |
|:----------|:--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|:--------------------------------------------------------------------|:---------|:-----------------|:------------|
| **PB-01** | Define ECB architecture, UML 2.5 diagrams (Activity, Class, Sequence, Package), and integrate Design Pattern                                                                                | Architectural Design & Extensibility (`REQ-01`, `REQ-02`, `REQ-95`) | High     | Assignment 2     | Done        |
| **PB-02** | Set up MySQL `crisissync_proto` schema and `Equipment` table with `version` column as single source of truth                                                                                | `REQ-26`–`REQ-29`, `REQ-88`                                         | High     | Assignment 2     | Done        |
| **PB-03** | Implement OCSF+ (`braude-ocsf-plus`) client-server infrastructure, dynamic IP/Port connection, `MessageEnvelope` protocol, and Server Push (no polling)                                     | `REQ-01`, `REQ-104`, `REQ-105`                                      | High     | Assignment 2     | Done        |
| **PB-04** | Implement Concurrency Control (Optimistic Locking via `version`) to prevent double-booking / Race Conditions and notify conflicts                                                           | `REQ-02`, `REQ-30`, `REQ-88`–`REQ-92`                               | High     | Assignment 2     | Done        |
| **PB-05** | Build Logistics Officer Client JavaFX UI (`LogisticsOfficerScreen`) for viewing equipment, updating maintenance status, transferring between stations, and live Broadcast sync              | `REQ-26`–`REQ-38`, `REQ-104`                                        | High     | Assignment 2     | Done        |
| **PB-06** | Build Server JavaFX Monitor UI (`ServerMonitorScreen`) displaying live client connections and real-time Concurrency & Audit Log                                                             | `REQ-01`, `REQ-02`, `REQ-131`–`REQ-133`                             | High     | Assignment 2     | Done        |
| **PB-07** | Implement user authentication, encrypted password storage, role-specific UIs (5 roles), and Admin account/role management                                                                   | `REQ-03`–`REQ-13`                                                   | High     | Assignment 3     | To Do       |
| **PB-08** | Implement personnel pool management, Field Commander dual-role rules, and exceptional availability updates (vacation/sick)                                                                  | `REQ-19`–`REQ-25`, `REQ-31`, `REQ-39`–`REQ-42`                      | High     | Assignment 3     | To Do       |
| **PB-09** | Implement emergency event lifecycle (Open, View, Cancel with cascading release) and real-time Event Status Screen with Server Push & overdue highlighting                                   | `REQ-52`–`REQ-57`, `REQ-101`–`REQ-111`, `REQ-117`–`REQ-121`         | High     | Assignment 3     | To Do       |
| **PB-10** | Implement task trees, DAG dependency validation (cycle detection), full task lifecycle (`Blocked` / `Ready` / `Active` / `Completed` / `Cancelled`), completion, and cascading cancellation | `REQ-58`–`REQ-84`, `REQ-112`–`REQ-116`                              | High     | Assignment 3     | To Do       |
| **PB-11** | Implement transactional all-or-nothing resource package reservation and extensible criteria-based auto-allocation (up to 2 non-blocking fallback retries)                                   | `REQ-85`–`REQ-100`                                                  | Medium   | Assignment 3     | To Do       |
| **PB-12** | Implement field operations: shift/readiness reporting, assigned/commanded task viewing, real-time equipment malfunction reporting, and Dispatcher replacement allocation                    | `REQ-14`–`REQ-18`, `REQ-43`–`REQ-51`                                | Medium   | Assignment 3     | To Do       |
| **PB-13** | Implement event closing workflow, operating cost calculation (personnel hours, engine hours, consumables), and External National Clearing System integration with Transaction Token         | `REQ-122`–`REQ-130`                                                 | Medium   | Assignment 3     | To Do       |
| **PB-14** | Implement full read-only Event History & Audit Log with Admin filtering (date range, event type, status) and complete action timeline                                                       | `REQ-131`–`REQ-138`                                                 | Medium   | Assignment 3     | To Do       |
| **PB-15** | Implement automated monthly and on-demand reports: graphical Resource Utilization Report and SLA Compliance Report (Admin view)                                                             | `REQ-139`–`REQ-145`                                                 | Low      | Assignment 3     | To Do       |
| **PB-16** | Implement Admin Data Import module supporting `SQL`, `JSON`, and `CSV` files for loading users, personnel, and equipment                                                                    | `REQ-146`–`REQ-149`                                                 | Low      | Assignment 3     | To Do       |
| **PB-17** | Execute distributed 4-station integration tests (1 Server + 3 Clients), Race Condition verification, and requirement-mapped JUnit tests                                                     | `TEST-01`–`TEST-149` (`REQ-01`, `REQ-02`, `REQ-91`, `REQ-92`)       | High     | Assignment 2 & 3 | In Progress |

---

## 3. Weekly Sprint Planning & Tracking (4 Sprints)

### Sprint 1 (20.11 – 26.11)

**Sprint Goal:** Establish the CrisisSync ECB Class Diagram, Activity Diagrams, initial MySQL schema, and UI wireframes.

| Task ID | PB Ref | Task Description                                                                                   | Est. Hours | Assignee                                       | End-of-Sprint Status |
|:--------|:-------|:---------------------------------------------------------------------------------------------------|:----------:|:-----------------------------------------------|:---------------------|
| S1-1    | PB-01  | Build complete ECB Class Diagram (`<<boundary>>`, `<<control>>`, `<<entity>>`, OCSF+, JavaFX, DAO) |     8      | Mohammad Nawatha, Ilya Kaganovsky, Saed Khatib | Done                 |
| S1-2    | PB-01  | Model 2 Activity Diagrams with Swimlanes (Resource Package Reservation & SLA Report Generation)    |     6      | Noga Feldman, Oriyan Eliguev                   | Done                 |
| S1-3    | PB-02  | Design initial MySQL schema for `Equipment`, `Resource`, and `Station` entities                    |     4      | Ilya Kaganovsky                                | Done                 |
| S1-4    | PB-05  | Design UI wireframes for `LogisticsOfficerScreen` and `ServerMonitorScreen`                        |     4      | Oriyan Eliguev, Noga Feldman                   | Done                 |

---

### Sprint 2 (27.11 – 03.12)

**Sprint Goal:** Complete detailed UML 2.5 design — Package Diagram, Strategy Pattern integration, Sequence Diagrams,
and communication protocol contract.

| Task ID | PB Ref | Task Description                                                                                                                                                                | Est. Hours | Assignee                                       | End-of-Sprint Status |
|:--------|:-------|:--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|:----------:|:-----------------------------------------------|:---------------------|
| S2-1    | PB-01  | Define ECB layered architecture and package dependencies (`client`, `server`, `common`) — Package Diagram                                                                       |     5      | Mohammad Nawatha, Ilya Kaganovsky, Saed Khatib | Done                 |
| S2-2    | PB-01  | Integrate and document the **Strategy Pattern** (`AllocationStrategy`: `NearestLocationStrategy`, `FastestAvailabilityStrategy`) with an explicit UML Note on the Class Diagram |     4      | Mohammad Nawatha, Ilya Kaganovsky, Saed Khatib | Done                 |
| S2-3    | PB-01  | Create 2 ECB Sequence Diagrams (Resource Reservation with Race Condition `alt` blocks & SLA Reports)                                                                            |     6      | Noga Feldman, Oriyan Eliguev                   | Done                 |
| S2-4    | PB-03  | Define serializable protocol contract using OCSF+ `MessageEnvelope` and `common.protocol.MessageType`                                                                           |     4      | Mohammad Nawatha, Saed Khatib, Ilya Kaganovsky | Done                 |

---

### Sprint 3 (04.12 – 10.12)

**Sprint Goal:** Set up MySQL, implement Server & Client cores, build Optimistic Locking, and connect Server Monitor UI.

| Task ID | PB Ref | Task Description                                                                                                                                                                                                                            | Est. Hours | Assignee                      | End-of-Sprint Status |
|:--------|:-------|:--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|:----------:|:------------------------------|:---------------------|
| S3-1    | PB-02  | Create `crisissync_proto` schema and `Equipment` table in MySQL Workbench; implement `ResourceDAO` (`findAll`, `edit`)                                                                                                                      |     7      | Ilya Kaganovsky               | Done                 |
| S3-2    | PB-04  | Implement Server core logic (`CrisisSyncServer` extending `EnhancedServer` with per-action handlers), Optimistic Locking (`WHERE equipment_id = ? AND version = ?`), and `CONFLICT` / `BAD_REQUEST` handling in `ResourceManagerController` |     7      | Mohammad Nawatha, Saed Khatib | Done                 |
| S3-3    | PB-03  | Implement Client core logic (`ClientResourceController`, OCSF+ `EnhancedClient` request/push handling) and protocol payloads (`EquipmentUpdatesPayload`, `EquipmentEditRequest`)                                                            |     6      | Oriyan Eliguev                | Done                 |
| S3-4    | PB-06  | Implement JavaFX `ServerMonitorScreen` (`showClientConnected`, `showClientDisconnected`, `appendLog`) and server connection integration                                                                                                     |     5      | Noga Feldman                  | Done                 |
| S3-5    | PB-01  | Synchronize ECB Class Diagram with updated codebase methods and configure root `.gitignore`                                                                                                                                                 |     4      | Noga Feldman                  | Carried over         |

---

### Sprint 4 (11.12 – 17.12)

**Sprint Goal:** Complete Client JavaFX UI integration, verify end-to-end OCSF+ Broadcast, run 4-station concurrency
tests, and package Assignment 2.

| Task ID | PB Ref | Task Description                                                                                                                                                          | Est. Hours | Assignee                                       | End-of-Sprint Status |
|:--------|:-------|:--------------------------------------------------------------------------------------------------------------------------------------------------------------------------|:----------:|:-----------------------------------------------|:---------------------|
| S4-1    | PB-01  | *(Carried over from S3-5)* Finalize Class, Sequence, and Activity Diagram synchronization with the OCSF+ implementation and clean up root `.gitignore` / `.idea` tracking |     3      | Noga Feldman                                   | Done                 |
| S4-2    | PB-05  | Implement `LogisticsOfficerScreen` JavaFX UI (`onUpdateEquipmentClicked`, `onResourceUpdated`, `onConflict`) and verify integration with Client core                      |     7      | Oriyan Eliguev                                 | Done                 |
| S4-3    | PB-03  | Verify end-to-end OCSF+ communication (`MessageEnvelope` correlation & `onPush`), live Broadcast (`sendToAllClients`), and dynamic IP/Port client connection              |     6      | All team members                               | Done                 |
| S4-4    | PB-17  | Build standalone Server/Client JARs and execute 4-station live tests (Connect/Disconnect, Read/Write, Race Condition)                                                     |     5      | Mohammad Nawatha, Noga Feldman, Oriyan Eliguev | Done                 |
| S4-5    | PB-17  | Finalize `SPRINT_BACKLOG.md` and `ARCHITECTURE.md` documentation                                                                                                          |     3      | Noga Feldman                                   | Done                 |
| S4-6    | PB-17  | Verify GitHub commits, export PNG diagrams, and assemble `G04_Assignment2.zip`                                                                                            |     2      | Oriyan Eliguev, Noga Feldman                   | Done                 |
