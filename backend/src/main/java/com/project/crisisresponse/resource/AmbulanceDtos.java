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

public final class AmbulanceDtos {

    private AmbulanceDtos() {
    }

    public record Request(
            @NotBlank(message = "Vehicle number is required")
            @Size(max = 30, message = "Vehicle number must be at most 30 characters")
            String vehicleNumber,

            @NotNull(message = "Type is required")
            AmbulanceType type,

            @NotNull(message = "Capacity is required")
            @Min(value = 1, message = "Capacity must be at least 1")
            @Max(value = 20, message = "Capacity must be at most 20")
            Integer capacity,

            @Size(max = 500, message = "Medical equipment must be at most 500 characters")
            String medicalEquipment,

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
            String vehicleNumber,
            AmbulanceType type,
            int capacity,
            String medicalEquipment,
            double latitude,
            double longitude,
            ResourceStatus status,
            UUID currentZoneId,
            Instant updatedAt
    ) {
        public static Response from(Ambulance a) {
            return new Response(a.getId(), a.getVehicleNumber(), a.getType(), a.getCapacity(),
                    a.getMedicalEquipment(), a.getLatitude(), a.getLongitude(), a.getStatus(),
                    a.getCurrentZoneId(), a.getUpdatedAt());
        }
    }
}
