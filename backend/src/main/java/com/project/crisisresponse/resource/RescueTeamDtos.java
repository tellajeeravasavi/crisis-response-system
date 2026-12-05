package com.project.crisisresponse.resource;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class RescueTeamDtos {

    private RescueTeamDtos() {
    }

    public record Request(
            @NotBlank(message = "Team name is required")
            @Size(max = 120, message = "Team name must be at most 120 characters")
            String name,

            @NotNull(message = "Specialization is required")
            RescueSpecialization specialization,

            @NotNull(message = "Number of members is required")
            @Min(value = 1, message = "A team needs at least 1 member")
            @Max(value = 100, message = "A team can have at most 100 members")
            Integer members,

            @NotNull(message = "Latitude is required")
            @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
            @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90")
            Double latitude,

            @NotNull(message = "Longitude is required")
            @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
            @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180")
            Double longitude,

            ResourceStatus status
    ) {
    }

    public record Response(
            UUID id,
            String name,
            RescueSpecialization specialization,
            int members,
            double latitude,
            double longitude,
            ResourceStatus status,
            UUID currentZoneId,
            Instant updatedAt
    ) {
        public static Response from(RescueTeam t) {
            return new Response(t.getId(), t.getName(), t.getSpecialization(), t.getMembers(),
                    t.getLatitude(), t.getLongitude(), t.getStatus(), t.getCurrentZoneId(), t.getUpdatedAt());
        }
    }
}
