package com.project.crisisresponse.auth.security;

/** Reusable @PreAuthorize expressions, so the rules live in one place. */
public final class Authorities {

    private Authorities() {
    }

    public static final String ADMIN_ONLY = "hasRole('ADMIN')";

    /** Roles allowed to create/modify incidents, zones and plans. */
    public static final String COORDINATION = "hasAnyRole('ADMIN', 'RESPONSE_COORDINATOR')";
}
