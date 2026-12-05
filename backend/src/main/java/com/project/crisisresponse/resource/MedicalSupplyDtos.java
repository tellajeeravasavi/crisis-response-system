package com.project.crisisresponse.resource;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class MedicalSupplyDtos {

    private MedicalSupplyDtos() {
    }

    public record Request(
            @NotBlank(message = "Name is required")
            @Size(max = 150, message = "Name must be at most 150 characters")
            String name,

            @NotNull(message = "Category is required")
            SupplyCategory category,

            @NotNull(message = "Quantity is required")
            @Min(value = 0, message = "Quantity cannot be negative")
            Integer quantity,

            @NotBlank(message = "Unit is required")
            @Size(max = 20, message = "Unit must be at most 20 characters")
            String unit,

            @NotBlank(message = "Location name is required")
            @Size(max = 120, message = "Location name must be at most 120 characters")
            String locationName,

            @NotNull(message = "Latitude is required")
            @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
            @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90")
            Double latitude,

            @NotNull(message = "Longitude is required")
            @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
            @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180")
            Double longitude,

            @NotNull(message = "Minimum threshold is required")
            @Min(value = 0, message = "Minimum threshold cannot be negative")
            Integer minThreshold,

            LocalDate expiryDate
    ) {
    }

    public record Response(
            UUID id,
            String name,
            SupplyCategory category,
            int quantity,
            String unit,
            String locationName,
            double latitude,
            double longitude,
            int minThreshold,
            LocalDate expiryDate,
            boolean lowStock,
            boolean expired,
            Instant updatedAt
    ) {
        public static Response from(MedicalSupply s) {
            return new Response(s.getId(), s.getName(), s.getCategory(), s.getQuantity(), s.getUnit(),
                    s.getLocationName(), s.getLatitude(), s.getLongitude(), s.getMinThreshold(),
                    s.getExpiryDate(), s.isLowStock(), s.isExpired(LocalDate.now()), s.getUpdatedAt());
        }
    }
}
