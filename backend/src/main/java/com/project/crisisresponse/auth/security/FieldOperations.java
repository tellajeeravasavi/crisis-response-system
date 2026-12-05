package com.project.crisisresponse.auth.security;

/** Expression for endpoints that field operators may also use (e.g. updating resource status). */
public final class FieldOperations {

    private FieldOperations() {
    }

    public static final String COORDINATION_OR_FIELD = "hasAnyRole('ADMIN', 'RESPONSE_COORDINATOR', 'FIELD_OPERATOR')";
}
