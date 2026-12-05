package com.project.crisisresponse.system.dto;

import java.time.Instant;

public record SystemInfoResponse(
        String application,
        String version,
        String status,
        Instant serverTime,
        DatabaseInfo database
) {
}
