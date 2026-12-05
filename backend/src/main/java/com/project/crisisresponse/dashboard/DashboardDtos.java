package com.project.crisisresponse.dashboard;

import com.project.crisisresponse.incident.Severity;
import com.project.crisisresponse.zone.PriorityClass;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class DashboardDtos {

    private DashboardDtos() {
    }

    public record Summary(
            long activeIncidents,
            long totalZones,
            long criticalZones,
            long availableAmbulances,
            long totalAmbulances,
            long availableRescueTeams,
            long totalRescueTeams,
            long operationalHospitals,
            long openShelters,
            double averageResponseMinutes
    ) {
    }

    public record Charts(
            Map<String, Long> incidentsBySeverity,
            Map<String, Long> zonesByPriorityClass,
            Map<String, Long> ambulancesByStatus,
            Map<String, Long> suppliesStockByCategory
    ) {
    }

    public record MapPoint(
            UUID id,
            String type,
            String name,
            double latitude,
            double longitude,
            String status,
            String details
    ) {
    }

    public record MapData(
            List<MapPoint> points,
            int nodesCount,
            int roadsCount
    ) {
    }
}
