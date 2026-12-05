package com.project.crisisresponse.allocation.engine;

import com.project.crisisresponse.allocation.engine.AllocationModel.ZoneInfo;
import com.project.crisisresponse.incident.DisasterType;
import com.project.crisisresponse.incident.Severity;
import com.project.crisisresponse.zone.PriorityClass;
import com.project.crisisresponse.zone.RoadAccessibility;

import java.util.UUID;

final class TestFixtures {

    private TestFixtures() {
    }

    static ZoneInfo zone(String name, double lat, double lon, int population, int vulnerable, Severity severity,
                         DisasterType type, int medical, int rescue, int food, int water, double score, int rank) {
        return new ZoneInfo(UUID.randomUUID(), name, lat, lon, population, vulnerable, severity, type,
                RoadAccessibility.LIMITED, medical, rescue, food, water,
                10, 10, 10, 5, 5, score, PriorityClass.HIGH, rank);
    }
}
