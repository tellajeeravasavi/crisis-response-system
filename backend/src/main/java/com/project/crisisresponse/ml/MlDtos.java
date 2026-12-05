package com.project.crisisresponse.ml;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.project.crisisresponse.incident.DisasterType;
import com.project.crisisresponse.incident.Severity;
import com.project.crisisresponse.route.RiskLevel;
import com.project.crisisresponse.route.graph.RoutingProfile;
import com.project.crisisresponse.zone.PriorityClass;
import com.project.crisisresponse.zone.RoadAccessibility;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

public final class MlDtos {

    private MlDtos() {
    }

    public record RiskRequest(
            @NotNull DisasterType disasterType,
            @NotNull Severity severity,
            @NotNull @Min(1) Integer population,
            @NotNull @DecimalMin("0.0") @DecimalMax("1.0") Double vulnerableRatio,
            @NotNull RoadAccessibility roadAccessibility,
            @NotNull @DecimalMin("0.0") Double distanceToHospital,
            @Min(0) Integer availableResources
    ) {
    }

    public record RiskResponse(
            @JsonProperty("priority_score") double priorityScore,
            @JsonProperty("priority_class") PriorityClass priorityClass,
            @JsonProperty("model_version") String modelVersion,
            @JsonProperty("is_fallback") boolean isFallback
    ) {
    }

    public record DemandRequest(
            @NotNull DisasterType disasterType,
            @NotNull Severity severity,
            @NotNull @Min(1) Integer population,
            @NotNull @Min(0) Integer vulnerablePopulation,
            @NotNull RoadAccessibility roadAccessibility,
            @Min(0) Integer medicalRequirement,
            @Min(0) Integer rescueRequirement
    ) {
    }

    public record DemandResponse(
            @JsonProperty("demand_ambulances") int demandAmbulances,
            @JsonProperty("demand_rescue_teams") int demandRescueTeams,
            @JsonProperty("demand_supplies") int demandSupplies,
            @JsonProperty("model_version") String modelVersion,
            @JsonProperty("is_fallback") boolean isFallback
    ) {
    }

    public record ResponseTimeRequest(
            @NotNull @DecimalMin("0.1") Double distanceKm,
            @NotNull RoadAccessibility roadAccessibility,
            @NotNull RiskLevel roadRiskLevel,
            @NotNull Severity severity,
            @NotNull RoutingProfile vehicleType
    ) {
    }

    public record ResponseTimeResponse(
            @JsonProperty("estimated_minutes") double estimatedMinutes,
            @JsonProperty("model_version") String modelVersion,
            @JsonProperty("is_fallback") boolean isFallback
    ) {
    }

    public record StatusResponse(
            String status,
            String service,
            @JsonProperty("models_loaded") boolean modelsLoaded,
            @JsonProperty("active_models") Map<String, Boolean> activeModels,
            String clientMode
    ) {
    }
}
