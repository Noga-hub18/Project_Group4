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
        UPDATE_RESOURCE
}
