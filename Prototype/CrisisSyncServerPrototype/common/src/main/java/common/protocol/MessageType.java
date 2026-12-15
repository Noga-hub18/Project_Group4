package common.protocol;

// The actions of the CrisisSync protocol. Every request is sent inside an OCSF+ MessageEnvelope
// with one of these actions; the answer comes back in an envelope with the same action and a
// status (OK / CONFLICT / ERROR ...). Push messages from the server use an action too.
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
    // Push from the server to every client after a successful equipment update (live sync).
        RESOURCE_UPDATED,
    // Prototype: update one equipment item (status / station) with optimistic locking.
    // The sender gets the answer (OK or CONFLICT); every client gets a RESOURCE_UPDATED push.
        UPDATE_RESOURCE,

    // Full-system actions: designed in the class diagram, implemented in Assignment 3.
    // Not used by the prototype yet.
        DEACTIVATE_USER,
        RESET_PASSWORD,
        GET_USERS,
        GET_USER,
        CHANGE_USERNAME,
        GET_PERSONNEL_POOL,
        ADD_STAFF_MEMBER,
        ADD_EQUIPMENT,
        REMOVE_RESOURCE,
        UPDATE_AVAILABILITY,
        GET_OPEN_EVENTS,
        LEAVE_EVENT_STATUS,
        DEFINE_PACKAGE,
        REMOVE_DEPENDENCY,
        GET_CANCELLATION_IMPACT,
        GET_MY_TASKS,
        GET_REPORTS,
        GET_REPORT,
        GET_EVENT_DETAILS,
        INCIDENT_UPDATED
}
