package com.project.crisisresponse.responseplan;

import java.util.List;

/**
 * Snapshot of the facts a decision was based on. It is stored with each plan item so the plan can be
 * explained later exactly as it was decided, even if zone data or scoring rules change afterwards.
 */
public record ItemRationale(
        String zoneName,
        int rank,
        double priorityScore,
        String priorityClass,
        String severity,
        String roadAccessibility,
        int population,
        int vulnerablePopulation,
        double severityPoints,
        double populationPoints,
        double vulnerabilityPoints,
        double accessibilityPoints,
        double facilityPoints,
        int patients,
        int displaced,
        int requiredAmbulances,
        int requiredRescueTeams,
        int requiredMedicalUnits,
        List<String> notes
) {
}
