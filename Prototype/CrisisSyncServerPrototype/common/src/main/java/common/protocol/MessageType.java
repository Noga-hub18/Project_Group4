package common.protocol;

public enum MessageType {
        LOGIN,
        LOGOUT,
        CREATE_USER,
        ASSIGN_ROLE,
        IMPORT_DATA,
        REPORT_SHIFT,
        REPORT_READINESS,
        GET_RESOURCES,
        UPDATE_MAINTENANCE,
        TRANSFER_EQUIPMENT,
        REPORT_MALFUNCTION,
        OPEN_EVENT,
        GET_EVENT_STATUS,
        CANCEL_EVENT,
        CLOSE_EVENT,
        ADD_TASK,
        ADD_DEPENDENCY,
        CANCEL_TASK,
        COMPLETE_TASK,
        RESERVE_PACKAGE,
        AUTO_ALLOCATE,
        REPLACE_ITEM,
        GET_HISTORY,
        GENERATE_REPORT,
        TASK_UPDATED,
        RESOURCE_UPDATED,
    // Prototype: update one equipment item (status / station) with optimistic locking.
    // The server answers the sender with UPDATE_RESOURCE and broadcasts RESOURCE_UPDATED to all.
        UPDATE_RESOURCE,
        CONFLICT,
        ERROR,
        OK
}
