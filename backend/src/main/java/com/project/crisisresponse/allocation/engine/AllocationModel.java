package com.project.crisisresponse.allocation.engine;

import com.project.crisisresponse.common.FacilityStatus;
import com.project.crisisresponse.hospital.HospitalSpecialization;
import com.project.crisisresponse.incident.DisasterType;
import com.project.crisisresponse.incident.Severity;
import com.project.crisisresponse.resource.AmbulanceType;
import com.project.crisisresponse.resource.RescueSpecialization;
import com.project.crisisresponse.resource.SupplyCategory;
import com.project.crisisresponse.route.graph.RoadGraph;
import com.project.crisisresponse.shelter.ShelterFacility;
import com.project.crisisresponse.zone.AffectedZone;
import com.project.crisisresponse.zone.PriorityClass;
import com.project.crisisresponse.zone.RoadAccessibility;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Plain data carried into and out of the optimizer. No JPA entities, so the algorithm can be
 * unit-tested without a database and reused by the what-if simulation.
 */
public final class AllocationModel {

    private AllocationModel() {
    }

    // ---------------- input ----------------

    public record ZoneInfo(UUID id, String name, double latitude, double longitude,
                           int population, int vulnerablePopulation, Severity severity, DisasterType disasterType,
                           RoadAccessibility roadAccessibility,
                           int medicalRequirement, int rescueRequirement, int foodRequirement, int waterRequirement,
                           double severityPoints, double populationPoints, double vulnerabilityPoints,
                           double accessibilityPoints, double facilityPoints,
                           double priorityScore, PriorityClass priorityClass, int rank) {

        public static ZoneInfo from(AffectedZone zone, DisasterType disasterType, int rank) {
            return new ZoneInfo(zone.getId(), zone.getName(), zone.getLatitude(), zone.getLongitude(),
                    zone.getPopulation(), zone.getVulnerablePopulation(), zone.getSeverity(), disasterType,
                    zone.getRoadAccessibility(), zone.getMedicalRequirement(), zone.getRescueRequirement(),
                    zone.getFoodRequirement(), zone.getWaterRequirement(),
                    zone.getSeverityPoints(), zone.getPopulationPoints(), zone.getVulnerabilityPoints(),
                    zone.getAccessibilityPoints(), zone.getFacilityPoints(),
                    zone.getPriorityScore(), zone.getPriorityClass(), rank);
        }
    }

    public record AmbulanceInfo(UUID id, String label, AmbulanceType type, int capacity,
                                double latitude, double longitude) {
    }

    public record TeamInfo(UUID id, String label, RescueSpecialization specialization, int members,
                           double latitude, double longitude) {
    }

    public record SupplyInfo(UUID id, String name, SupplyCategory category, int quantity, String unit,
                             int minThreshold) {
    }

    public record HospitalInfo(UUID id, String name, double latitude, double longitude,
                               int availableBeds, int availableIcuBeds, HospitalSpecialization specialization,
                               boolean ambulanceAccessible, FacilityStatus status) {
    }

    public record ShelterInfo(UUID id, String name, double latitude, double longitude, int availableCapacity,
                              RoadAccessibility accessibility, Set<ShelterFacility> facilities,
                              FacilityStatus status) {
    }

    /** zones must be sorted by priority, highest first. */
    public record AllocationInput(List<ZoneInfo> zones, List<AmbulanceInfo> ambulances, List<TeamInfo> teams,
                                  List<SupplyInfo> supplies, List<HospitalInfo> hospitals,
                                  List<ShelterInfo> shelters, RoadGraph graph) {
    }

    // ---------------- output ----------------

    /** What a zone is estimated to need. */
    public record ZoneDemand(int patients, int displaced, int ambulances, int rescueTeams,
                             int medicalSupplyUnits, int foodUnits, int waterUnits) {
    }

    public record ResourceAssignment(UUID resourceId, String label, String detail,
                                     double travelMinutes, double score, int round) {
    }

    public record SupplyAssignment(UUID supplyId, String name, SupplyCategory category,
                                   int quantity, String unit) {
    }

    public record FacilityChoice(UUID id, String name, double score, double travelMinutes, double distanceKm,
                                 int coveragePercent, Map<String, Double> breakdown) {
    }

    public record ZoneAllocation(ZoneInfo zone, ZoneDemand demand,
                                 List<ResourceAssignment> ambulances, List<ResourceAssignment> teams,
                                 List<SupplyAssignment> supplies,
                                 FacilityChoice hospital, FacilityChoice shelter,
                                 List<UUID> responderRoute, List<UUID> evacuationRoute,
                                 Double estimatedResponseMinutes,
                                 List<String> notes, List<String> warnings, boolean shortfall) {
    }

    public record AllocationResult(List<ZoneAllocation> zones, List<String> warnings,
                                   Double averageResponseMinutes, Double worstResponseMinutes,
                                   int shortfallZones) {
    }
}
