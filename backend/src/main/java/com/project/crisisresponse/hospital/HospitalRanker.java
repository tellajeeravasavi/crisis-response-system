package com.project.crisisresponse.hospital;

import com.project.crisisresponse.common.FacilityStatus;
import com.project.crisisresponse.incident.DisasterType;
import com.project.crisisresponse.incident.Severity;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Scores hospitals out of 100, so the answer is never just "the nearest one":
 *
 *   capacity        30  free beds compared with the patients expected
 *   ICU             20  free ICU beds compared with the ICU beds expected (HIGH/CRITICAL zones need ICU)
 *   distance        25  closer is better; zero points at 60+ minutes
 *   accessibility   10  can ambulances reach the entrance
 *   specialization  15  exact match for the disaster type (e.g. burns for fire) beats general beats other
 *
 * A LIMITED hospital keeps only 70% of its capacity and ICU points. Closed/full hospitals,
 * hospitals without free beds and unreachable hospitals are not candidates at all.
 */
@Component
public class HospitalRanker {

    static final double MAX_CAPACITY = 30;
    static final double MAX_ICU = 20;
    static final double MAX_DISTANCE = 25;
    static final double MAX_ACCESS = 10;
    static final double MAX_SPECIALIZATION = 15;
    static final double LIMITED_FACTOR = 0.7;
    static final double DISTANCE_CUTOFF_MINUTES = 60.0;

    public record Candidate(UUID id, String name, int availableBeds, int availableIcuBeds,
                            HospitalSpecialization specialization, boolean ambulanceAccessible,
                            FacilityStatus status, double travelMinutes) {
    }

    public record Need(DisasterType disasterType, Severity severity, int patients) {
    }

    public record Ranked(Candidate candidate, double capacityPoints, double icuPoints, double distancePoints,
                         double accessibilityPoints, double specializationPoints, double totalScore) {
    }

    /** ICU beds expected to be needed: 10% of patients, only for HIGH and CRITICAL zones. */
    public static int icuNeeded(Severity severity, int patients) {
        boolean serious = severity == Severity.HIGH || severity == Severity.CRITICAL;
        return serious ? (int) Math.ceil(patients * 0.10) : 0;
    }

    public List<Ranked> rank(Need need, List<Candidate> candidates) {
        List<Ranked> ranked = new ArrayList<>();
        for (Candidate c : candidates) {
            if (!c.status().canReceivePeople() || c.availableBeds() <= 0
                    || Double.isInfinite(c.travelMinutes()) || Double.isNaN(c.travelMinutes())) {
                continue;
            }
            ranked.add(score(need, c));
        }
        ranked.sort((a, b) -> {
            int byScore = Double.compare(b.totalScore(), a.totalScore());
            if (byScore != 0) {
                return byScore;
            }
            int byTime = Double.compare(a.candidate().travelMinutes(), b.candidate().travelMinutes());
            return byTime != 0 ? byTime : a.candidate().name().compareTo(b.candidate().name());
        });
        return ranked;
    }

    private Ranked score(Need need, Candidate c) {
        int patients = Math.max(1, need.patients());
        double factor = c.status() == FacilityStatus.LIMITED ? LIMITED_FACTOR : 1.0;

        double capacity = MAX_CAPACITY * Math.min(1.0, (double) c.availableBeds() / patients) * factor;

        int icuNeeded = icuNeeded(need.severity(), patients);
        double icuShare = icuNeeded == 0
                ? (c.availableIcuBeds() > 0 ? 1.0 : 0.5)
                : Math.min(1.0, (double) c.availableIcuBeds() / icuNeeded);
        double icu = MAX_ICU * icuShare * factor;

        double distance = MAX_DISTANCE * (1.0 - Math.min(1.0, c.travelMinutes() / DISTANCE_CUTOFF_MINUTES));
        double access = c.ambulanceAccessible() ? MAX_ACCESS : 0.0;
        double specialization = MAX_SPECIALIZATION * specializationMatch(need.disasterType(), c.specialization());

        double total = capacity + icu + distance + access + specialization;
        return new Ranked(c, round2(capacity), round2(icu), round2(distance), round2(access),
                round2(specialization), round2(total));
    }

    /** 1.0 for the specialization best suited to the disaster, 0.6 for a general hospital, 0.2 otherwise. */
    private double specializationMatch(DisasterType type, HospitalSpecialization specialization) {
        HospitalSpecialization preferred = switch (type) {
            case FIRE -> HospitalSpecialization.BURNS;
            case EARTHQUAKE, LANDSLIDE, CYCLONE -> HospitalSpecialization.TRAUMA;
            case FLOOD, OTHER -> HospitalSpecialization.GENERAL;
        };
        if (specialization == preferred) {
            return 1.0;
        }
        return specialization == HospitalSpecialization.GENERAL ? 0.6 : 0.2;
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
