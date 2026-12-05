package com.project.crisisresponse.zone.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.project.crisisresponse.incident.Severity;
import com.project.crisisresponse.zone.RoadAccessibility;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Used for both create (POST) and full update (PUT) of an affected zone. */
public record ZoneRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 120, message = "Name must be at most 120 characters")
        String name,

        @NotNull(message = "Latitude is required")
        @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
        @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90")
        Double latitude,

        @NotNull(message = "Longitude is required")
        @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
        @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180")
        Double longitude,

        @NotNull(message = "Population is required")
        @Min(value = 1, message = "Population must be greater than 0")
        Integer population,

        @NotNull(message = "Vulnerable population is required")
        @Min(value = 0, message = "Vulnerable population cannot be negative")
        Integer vulnerablePopulation,

        @NotNull(message = "Severity is required")
        Severity severity,

        @NotNull(message = "Road accessibility is required")
        RoadAccessibility roadAccessibility,

        @NotNull(message = "Number of nearby hospitals is required")
        @Min(value = 0, message = "Nearby hospitals cannot be negative")
        Integer nearbyHospitals,

        @NotNull(message = "Number of nearby shelters is required")
        @Min(value = 0, message = "Nearby shelters cannot be negative")
        Integer nearbyShelters,

        @Min(value = 0, message = "Medical requirement cannot be negative")
        Integer medicalRequirement,

        @Min(value = 0, message = "Rescue requirement cannot be negative")
        Integer rescueRequirement,

        @Min(value = 0, message = "Food requirement cannot be negative")
        Integer foodRequirement,

        @Min(value = 0, message = "Water requirement cannot be negative")
        Integer waterRequirement
) {
    @JsonIgnore
    @AssertTrue(message = "Vulnerable population cannot exceed total population")
    public boolean isVulnerableWithinPopulation() {
        return population == null || vulnerablePopulation == null || vulnerablePopulation <= population;
    }
}
