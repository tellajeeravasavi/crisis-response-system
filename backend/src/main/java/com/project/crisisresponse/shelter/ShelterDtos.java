package com.project.crisisresponse.shelter;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.project.crisisresponse.common.FacilityStatus;
import com.project.crisisresponse.zone.RoadAccessibility;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class ShelterDtos {

    private ShelterDtos() {
    }

    public record Request(
            @NotBlank(message = "Name is required")
            @Size(max = 150, message = "Name must be at most 150 characters")
            String name,

            @NotNull(message = "Latitude is required")
            @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
            @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90")
            Double latitude,

            @NotNull(message = "Longitude is required")
            @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
            @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180")
            Double longitude,

            @NotNull(message = "Total capacity is required")
            @Min(value = 0, message = "Total capacity cannot be negative")
            Integer totalCapacity,

            @NotNull(message = "Available capacity is required")
            @Min(value = 0, message = "Available capacity cannot be negative")
            Integer availableCapacity,

            @NotNull(message = "Road accessibility is required")
            RoadAccessibility roadAccessibility,

            FacilityStatus status,
            Set<ShelterFacility> facilities
    ) {
        @JsonIgnore
        @AssertTrue(message = "Available capacity cannot exceed total capacity")
        public boolean isAvailableWithinTotal() {
            return availableCapacity == null || totalCapacity == null || availableCapacity <= totalCapacity;
        }
    }

    public record CapacityRequest(
            @NotNull(message = "Available capacity is required")
            @Min(value = 0, message = "Available capacity cannot be negative")
            Integer availableCapacity,
            FacilityStatus status
    ) {
    }

    public record Response(
            UUID id,
            String name,
            double latitude,
            double longitude,
            int totalCapacity,
            int availableCapacity,
            RoadAccessibility roadAccessibility,
            FacilityStatus status,
            List<ShelterFacility> facilities,
            Instant updatedAt
    ) {
        public static Response from(Shelter s) {
            return new Response(s.getId(), s.getName(), s.getLatitude(), s.getLongitude(), s.getTotalCapacity(),
                    s.getAvailableCapacity(), s.getRoadAccessibility(), s.getStatus(),
                    s.getFacilities().stream().sorted().toList(), s.getUpdatedAt());
        }
    }

    public record RecommendRequest(
            @NotNull(message = "Zone id is required") UUID zoneId,
            @Min(value = 1, message = "Limit must be at least 1")
            @Max(value = 10, message = "Limit must be at most 10")
            Integer limit
    ) {
    }

    public record Recommendation(
            int rank,
            UUID shelterId,
            String name,
            double totalScore,
            Map<String, Double> scoreBreakdown,
            double travelMinutes,
            double distanceKm,
            int availableCapacity,
            int peopleToShelter,
            int coveragePercent,
            List<ShelterFacility> facilities
    ) {
    }
}
