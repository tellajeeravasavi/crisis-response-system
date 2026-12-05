package com.project.crisisresponse.responseplan;

public enum PlanStatus {
    /** Generated, not yet applied: no resource is reserved. */
    DRAFT,
    /** Applied: ambulances and teams are ASSIGNED and supplies are deducted. */
    APPROVED,
    /** Replaced by a newer draft. */
    SUPERSEDED,
    CANCELLED
}
