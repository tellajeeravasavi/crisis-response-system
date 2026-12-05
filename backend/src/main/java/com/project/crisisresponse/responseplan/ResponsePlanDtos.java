package com.project.crisisresponse.responseplan;

import com.project.crisisresponse.route.RouteDtos;
import com.project.crisisresponse.zone.PriorityClass;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class ResponsePlanDtos {

    private ResponsePlanDtos() {
    }

    public record GenerateRequest(@NotNull(message = "Incident id is required") UUID incidentId) {
    }

    public record Summary(UUID id, UUID incidentId, int version, PlanStatus status, String algorithm,
                          String generatedBy, Instant createdAt, String approvedBy, Instant approvedAt,
                          int zonesCount, int shortfallZones,
                          Double averageResponseMinutes, Double worstResponseMinutes) {
    }

    public record Demand(int ambulances, int rescueTeams, int medicalSupplyUnits) {
    }

    public record Assignment(UUID resourceId, String label, String detail,
                             Double travelMinutes, Double score, Integer round) {
    }

    public record SupplyLine(UUID supplyId, String name, String category, int quantity, String unit) {
    }

    public record Facility(UUID id, String name, Double score, Integer coveragePercent, Double travelMinutes) {
    }

    public record Item(UUID id, UUID zoneId, String zoneName, int rank, double priorityScore,
                       PriorityClass priorityClass, Demand demand,
                       List<Assignment> ambulances, List<Assignment> rescueTeams, List<SupplyLine> supplies,
                       Facility hospital, Facility shelter, Double estimatedResponseMinutes,
                       List<RouteDtos.Point> responderRoute, List<RouteDtos.Point> evacuationRoute,
                       List<String> warnings) {
    }

    public record Plan(Summary summary, List<String> warnings, List<Item> items) {
    }

    public record ZoneExplanation(String zoneName, int rank, String headline, List<String> reasons,
                                  List<String> decisions, List<String> warnings) {
    }

    public record Explanation(UUID planId, int version, String summary, List<ZoneExplanation> zones) {
    }
}
