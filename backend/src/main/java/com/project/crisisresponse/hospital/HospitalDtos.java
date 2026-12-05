package com.project.crisisresponse.hospital;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.project.crisisresponse.common.FacilityStatus;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public final class HospitalDtos {

    private HospitalDtos() {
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

            @NotNull(message = "Total beds is required")
            @Min(value = 0, message = "Total beds cannot be negative")
            Integer totalBeds,

            @NotNull(message = "Available beds is required")
            @Min(value = 0, message = "Available beds cannot be negative")
            Integer availableBeds,

            @NotNull(message = "ICU beds is required")
            @Min(value = 0, message = "ICU beds cannot be negative")
            Integer icuBeds,

            @NotNull(message = "Available ICU beds is required")
            @Min(value = 0, message = "Available ICU beds cannot be negative")
            Integer availableIcuBeds,

            @NotNull(message = "Emergency capacity is required")
            @Min(value = 0, message = "Emergency capacity cannot be negative")
            Integer emergencyCapacity,

            @NotNull(message = "Specialization is required")
            HospitalSpecialization specialization,

            @NotNull(message = "Ambulance accessibility is required")
            Boolean ambulanceAccessible,

            FacilityStatus status
    ) {
        @JsonIgnore
        @AssertTrue(message = "Available beds cannot exceed total beds")
        public boolean isAvailableBedsWithinTotal() {
            return availableBeds == null || totalBeds == null || availableBeds <= totalBeds;
        }

        @JsonIgnore
        @AssertTrue(message = "Available ICU beds cannot exceed ICU beds")
        public boolean isAvailableIcuWithinTotal() {
            return availableIcuBeds == null || icuBeds == null || availableIcuBeds <= icuBeds;
        }
    }

    public record CapacityRequest(
            @NotNull(message = "Available beds is required")
            @Min(value = 0, message = "Available beds cannot be negative")
            Integer availableBeds,

            @NotNull(message = "Available ICU beds is required")
            @Min(value = 0, message = "Available ICU beds cannot be negative")
            Integer availableIcuBeds,

            FacilityStatus status
    ) {
    }

    public record Response(
            UUID id,
            String name,
            double latitude,
            double longitude,
            int totalBeds,
            int availableBeds,
            int icuBeds,
            int availableIcuBeds,
            int emergencyCapacity,
            HospitalSpecialization specialization,
            boolean ambulanceAccessible,
            FacilityStatus status,
            Instant updatedAt
    ) {
        public static Response from(Hospital h) {
            return new Response(h.getId(), h.getName(), h.getLatitude(), h.getLongitude(), h.getTotalBeds(),
                    h.getAvailableBeds(), h.getIcuBeds(), h.getAvailableIcuBeds(), h.getEmergencyCapacity(),
                    h.getSpecialization(), h.isAmbulanceAccessible(), h.getStatus(), h.getUpdatedAt());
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
            UUID hospitalId,
            String name,
            double totalScore,
            Map<String, Double> scoreBreakdown,
            double travelMinutes,
            double distanceKm,
            int availableBeds,
            int availableIcuBeds,
            HospitalSpecialization specialization
    ) {
    }
}
