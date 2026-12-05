package com.project.crisisresponse.zone.scoring;

import com.project.crisisresponse.zone.PriorityClass;
import com.project.crisisresponse.zone.RoadAccessibility;
import com.project.crisisresponse.incident.Severity;
import org.springframework.stereotype.Component;

/**
 * Deterministic, explainable zone priority score on a 0-100 scale.
 *
 * Factor                      Max   Why it matters
 * --------------------------  ----  ----------------------------------------------------------
 * Severity of the zone         30   How bad the situation on the ground is.
 * Population exposed           20   More people at risk. Log-scaled so 10,000 is not 2x of 5,000.
 * Vulnerable share             25   Children, elderly, disabled, injured need help first and
 *                                   cannot self-evacuate. Uses the SHARE, saturating at 30%.
 * Access difficulty            15   Hard-to-reach zones need earlier planning (longer response).
 * Facility scarcity            10   Few hospitals/shelters nearby = fewer fallback options.
 *
 * Classes: CRITICAL >= 75, HIGH >= 55, MEDIUM >= 35, otherwise LOW.
 *
 * Phase 8 will replace "facility scarcity" with real resource availability once resources exist.
 * Complexity: O(1) per zone.
 */
@Component
public class PriorityScorer {

    public static final double MAX_SEVERITY = 30;
    public static final double MAX_POPULATION = 20;
    public static final double MAX_VULNERABILITY = 25;
    public static final double MAX_ACCESSIBILITY = 15;
    public static final double MAX_FACILITY = 10;

    /** Population at which the population factor reaches its maximum. */
    static final double POPULATION_REFERENCE = 10_000;
    /** Vulnerable share at which the vulnerability factor reaches its maximum. */
    static final double VULNERABLE_SATURATION = 0.30;

    static final double CRITICAL_THRESHOLD = 75;
    static final double HIGH_THRESHOLD = 55;
    static final double MEDIUM_THRESHOLD = 35;

    public PriorityResult score(ZoneScoringInput input) {
        validate(input);

        double severity = round2(severityPoints(input.severity()));
        double population = round2(populationPoints(input.population()));
        double vulnerability = round2(vulnerabilityPoints(input.vulnerablePopulation(), input.population()));
        double accessibility = round2(accessibilityPoints(input.roadAccessibility()));
        double facility = round2(facilityPoints(input.nearbyHospitals(), input.nearbyShelters()));

        double total = round2(severity + population + vulnerability + accessibility + facility);
        return new PriorityResult(severity, population, vulnerability, accessibility, facility,
                total, classify(total));
    }

    public PriorityClass classify(double totalScore) {
        if (totalScore >= CRITICAL_THRESHOLD) {
            return PriorityClass.CRITICAL;
        }
        if (totalScore >= HIGH_THRESHOLD) {
            return PriorityClass.HIGH;
        }
        if (totalScore >= MEDIUM_THRESHOLD) {
            return PriorityClass.MEDIUM;
        }
        return PriorityClass.LOW;
    }

    private double severityPoints(Severity severity) {
        return switch (severity) {
            case LOW -> 5;
            case MODERATE -> 12;
            case HIGH -> 21;
            case CRITICAL -> MAX_SEVERITY;
        };
    }

    private double populationPoints(int population) {
        double fraction = Math.log1p(population) / Math.log1p(POPULATION_REFERENCE);
        return MAX_POPULATION * Math.min(1.0, fraction);
    }

    private double vulnerabilityPoints(int vulnerable, int population) {
        double share = (double) vulnerable / population;
        return MAX_VULNERABILITY * Math.min(1.0, share / VULNERABLE_SATURATION);
    }

    private double accessibilityPoints(RoadAccessibility accessibility) {
        return switch (accessibility) {
            case GOOD -> 0;
            case LIMITED -> 5;
            case POOR -> 10;
            case CUT_OFF -> MAX_ACCESSIBILITY;
        };
    }

    private double facilityPoints(int hospitals, int shelters) {
        double hospitalScarcity = hospitals <= 0 ? 6 : hospitals == 1 ? 3 : 0;
        double shelterScarcity = shelters <= 0 ? 4 : shelters == 1 ? 2 : 0;
        return hospitalScarcity + shelterScarcity;
    }

    private void validate(ZoneScoringInput input) {
        if (input.population() <= 0) {
            throw new IllegalArgumentException("population must be greater than 0");
        }
        if (input.vulnerablePopulation() < 0 || input.vulnerablePopulation() > input.population()) {
            throw new IllegalArgumentException("vulnerable population must be between 0 and the total population");
        }
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
