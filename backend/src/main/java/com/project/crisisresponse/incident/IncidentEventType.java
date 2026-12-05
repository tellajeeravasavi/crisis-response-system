package com.project.crisisresponse.incident;

public enum IncidentEventType {
    CREATED,
    UPDATED,
    STATUS_CHANGED,
    ZONE_ADDED,
    ZONE_UPDATED,
    ZONE_REMOVED,
    // --- Phase 5-8 ---
    PLAN_GENERATED,
    PLAN_APPROVED,
    PLAN_CANCELLED
}
