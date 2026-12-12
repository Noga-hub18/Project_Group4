-- CrisisSync prototype database (Group 4, course 61756, Assignment 2)
-- Source: the Equipment table script from the assignment.
-- Run once in MySQL (Workbench / IntelliJ DB console) before starting the server.
-- Re-running resets the table to the 5 starting rows.

CREATE DATABASE IF NOT EXISTS crisissync_proto;
USE crisissync_proto;

DROP TABLE IF EXISTS Equipment;

CREATE TABLE Equipment (
    equipment_id       INT PRIMARY KEY,
    equipment_type     VARCHAR(50) NOT NULL,
    status             VARCHAR(30) NOT NULL,
    current_station_id INT NOT NULL,
    engine_hours       INT NOT NULL,
    last_status_update DATETIME NOT NULL,
    version            INT NOT NULL DEFAULT 1
);

INSERT INTO Equipment VALUES
(101, 'Ambulance',           'Available',    1, 420,  NOW(), 1),
(102, 'FireTruck',           'Available',    1, 890,  NOW(), 1),
(103, 'Bulldozer',           'OutOfService', 2, 1540, NOW(), 1),
(104, 'DecontaminationTent', 'Available',    3, 110,  NOW(), 1),
(105, 'Generator',           'Reserved',     2, 630,  NOW(), 1);
