package server.dao;

import common.entity.Equipment;
import common.entity.Resource;
import common.entity.ResourceStatus;
import common.protocol.EquipmentEditRequest;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Scanner;

// Temporary class: checks the DB connection and findAll(). Not part of the server.
public class DBCheck {

    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);

        // 1. Ask for the password until the connection works
        while (true) {
            System.out.print("DB password: ");
            DBConnector.setPassword(in.nextLine());
            try (Connection con = new DBConnector().getConnection()) {
                System.out.println("Connected to the DB");
                break;
            } catch (SQLException e) {
                System.out.println("Connection failed: " + e.getMessage());
            }
        }

        // 2. Call findAll() and print every row
        try {
            for (Resource r : new ResourceDAO().findAll()) {
                Equipment e = (Equipment) r;
                System.out.printf("%d  %s  %s  station=%d  version=%d%n",
                        e.getResourceId(), e.getType(), e.getStatus(),
                        e.getCurrentStationId(), e.getVersion());
            }
        } catch (SQLException e) {
            System.out.println("findAll failed: " + e.getMessage());
        }

        try {
            ResourceDAO dao = new ResourceDAO();
            EquipmentEditRequest changes = new EquipmentEditRequest(ResourceStatus.RESERVED, 2, null);

            // First update with version 1: should succeed
            boolean first = dao.edit(101, 1, changes);
            System.out.println("First update (version 1):  " + (first ? "SUCCESS" : "CONFLICT"));

            // Second update, again with version 1 (the old one): should be a conflict
            boolean second = dao.edit(101, 1, changes);
            System.out.println("Second update (version 1): " + (second ? "SUCCESS" : "CONFLICT"));

        } catch (SQLException e) {
            System.out.println("edit failed: " + e.getMessage());
        }
    }
}
