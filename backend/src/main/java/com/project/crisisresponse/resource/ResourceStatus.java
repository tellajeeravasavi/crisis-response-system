package com.project.crisisresponse.resource;

public enum ResourceStatus {
    AVAILABLE,
    ASSIGNED,
    IN_TRANSIT,
    BUSY,
    MAINTENANCE,
    OFFLINE;

    /** True while the resource is working on a response. */
    public boolean isOnAssignment() {
        return this == ASSIGNED || this == IN_TRANSIT || this == BUSY;
    }
}
