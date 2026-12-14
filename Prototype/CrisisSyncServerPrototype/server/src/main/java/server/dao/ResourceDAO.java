package server.dao;
import common.entity.Equipment;
import common.entity.EquipmentType;
import common.entity.Resource;
import common.entity.ResourceStatus;
import common.protocol.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.ArrayList;

public class ResourceDAO {
    private final DBConnector dbConnector = new DBConnector();

    // Returns all equipment from the DB, sorted by id.
    public List<Resource> findAll() throws SQLException {
        String sql = "SELECT equipment_id, equipment_type, status, current_station_id, "
                + "engine_hours, last_status_update, version "
                + "FROM Equipment ORDER BY equipment_id";

        List<Resource> result = new ArrayList<>();

        try (Connection con = dbConnector.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet resultSet = ps.executeQuery()) {

            while (resultSet.next()) {                 // one loop pass = one row
                result.add(mapEquipment(resultSet));
            }
        }
        return result;
    }

    // Returns the equipment with the given id, or null if there is no such id.
    public Resource findById(int resourceId) throws SQLException {
        String sql = "SELECT equipment_id, equipment_type, status, current_station_id, "
                + "engine_hours, last_status_update, version "
                + "FROM Equipment WHERE equipment_id = ?";

        try (Connection con = dbConnector.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, resourceId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapEquipment(rs);    // found: build the object from the row
                }
                return null;                    // no row with this id
            }
        }
    }

    // Returns the available equipment of one type.
    public List<Resource> findAvailable(EquipmentType type) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    // Adds a new resource and returns its id.
    public int insert(Resource resource) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    // Deletes a resource.
    public void delete(int resourceId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
    // Prototype update: one method changes status and/or station in a single UPDATE.
    // (The full system keeps updateStatus / updateStation as in the class diagram.)

    // Optimistic locking: MySQL locks the row during this single UPDATE, so the version
// check (WHERE version = ?) and the write happen together. If another client updated
// the row first, the version no longer matches and 0 rows are updated (conflict).
    public boolean edit(int equipmentId, int seenVersion, EquipmentEditRequest changes) throws SQLException {
        if (changes == null || !changes.hasChanges()) {
            throw new IllegalArgumentException("Nothing to update");
        }

        // 1. Build the SET part only from the fields that are not null
        StringBuilder sql = new StringBuilder("UPDATE Equipment SET ");
        if (changes.getNewStatus() != null)      sql.append("status = ?, ");
        if (changes.getNewStationId() != null)   sql.append("current_station_id = ?, ");
        if (changes.getNewEngineHours() != null) sql.append("engine_hours = ?, ");
        sql.append("last_status_update = NOW(), version = version + 1 ");
        sql.append("WHERE equipment_id = ? AND version = ?");
        if (changes.getNewStatus() == ResourceStatus.RESERVED) {
            sql.append(" AND status = 'Available'");
        }

        try (Connection con = dbConnector.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            // 2. Fill the ? in the same order as above
            int i = 1;
            if (changes.getNewStatus() != null)      ps.setString(i++, statusToDb(changes.getNewStatus()));
            if (changes.getNewStationId() != null)   ps.setInt(i++, changes.getNewStationId());
            if (changes.getNewEngineHours() != null) ps.setInt(i++, changes.getNewEngineHours());
            ps.setInt(i++, equipmentId);
            ps.setInt(i,   seenVersion);

            // 3. 1 row = updated, 0 rows = the version changed (conflict), not available, or no such id
            return ps.executeUpdate() == 1;
        }
    }

    // Reserves several resources for a task: all of them, or none.
    public boolean reservePackageAtomically(int taskId, List<Integer> resourceIds) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    // Updates only the status. Returns false if the version changed (CONFLICT).
    public boolean updateStatus(int resourceId, int seenVersion, ResourceStatus status) throws SQLException {
        if (resourceId <= 0) {
            throw new IllegalArgumentException("Resource ID must be greater than 0");
        }
        if (status == null) {
            throw new IllegalArgumentException("Status cannot be null");
        }
        String sql = "UPDATE Equipment SET status = ?, last_status_update = NOW(), version = version + 1 "
                + "WHERE equipment_id = ? AND version = ?";
        try (Connection con = dbConnector.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, statusToDb(status));
            ps.setInt(2, resourceId);
            ps.setInt(3, seenVersion);
            return ps.executeUpdate() == 1;
        }
    }

    // Frees all the resources of a task.
    public void releaseByTask(int taskId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    // Helper method to convert a status from its DB text to the Java enum, e.g. "OutOfService" -> OUT_OF_SERVICE.
    // Used when building objects from DB rows.
    private ResourceStatus statusFromDb(String dbValue) {
        return switch (dbValue) {
            case "Available" -> ResourceStatus.AVAILABLE;
            case "Reserved" -> ResourceStatus.RESERVED;
            case "NotAvailable" -> ResourceStatus.NOT_AVAILABLE;
            case "OutOfService" -> ResourceStatus.OUT_OF_SERVICE;
            default -> throw new IllegalArgumentException("Unknown status in DB: " + dbValue);
        };
    }

    private String statusToDb(ResourceStatus status) {
        switch (status) {
            case AVAILABLE:      return "Available";
            case RESERVED:       return "Reserved";
            case NOT_AVAILABLE:  return "NotAvailable";
            case OUT_OF_SERVICE: return "OutOfService";
            default: throw new IllegalArgumentException("Unknown status: " + status);
        }
    }

    // Helper method to convert an equipment type from its DB text to the Java enum, e.g. "FireTruck" -> FIRE_TRUCK.
    // Used when building objects from DB rows.
    private EquipmentType typeFromDb(String dbValue) {
        return switch (dbValue) {
            case "Ambulance" -> EquipmentType.AMBULANCE;
            case "FireTruck" -> EquipmentType.FIRE_TRUCK;
            case "Bulldozer" -> EquipmentType.BULLDOZER;
            case "DecontaminationTent" -> EquipmentType.DECONTAMINATION_TENT;
            case "Generator" -> EquipmentType.GENERATOR;
            default -> throw new IllegalArgumentException("Unknown equipment type in DB: " + dbValue);
        };
    }

    private String typeToDb(EquipmentType type) {
        return switch (type) {
            case AMBULANCE -> "Ambulance";
            case FIRE_TRUCK -> "FireTruck";
            case BULLDOZER -> "Bulldozer";
            case DECONTAMINATION_TENT -> "DecontaminationTent";
            case GENERATOR -> "Generator";
        };
    }

    // Builds an Equipment object from the current row of the result.
    private Equipment mapEquipment(ResultSet rs) throws SQLException {
        return new Equipment(
                rs.getInt("equipment_id"),
                this.typeFromDb(rs.getString("equipment_type")),
                this.statusFromDb(rs.getString("status")),
                rs.getInt("current_station_id"),
                rs.getInt("engine_hours"),
                rs.getObject("last_status_update", LocalDateTime.class),
                rs.getInt("version"));

    }
}
