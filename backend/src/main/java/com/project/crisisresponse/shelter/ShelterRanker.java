package com.project.crisisresponse.shelter;

import com.project.crisisresponse.common.FacilityStatus;
import com.project.crisisresponse.zone.RoadAccessibility;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Scores shelters out of 100:
 *   distance      35  closer is better; zero points at 60+ minutes
 *   capacity      35  free places compared with the people to shelter
 *   accessibility 15  GOOD 15, LIMITED 10, POOR 5, CUT_OFF 0
 *   facilities    15  share of the essential facilities (water, food, medical, sanitation, power)
 * Full/closed shelters, shelters without free places and cut-off or unreachable shelters are excluded.
 */
@Component
public class ShelterRanker {

    static final double MAX_DISTANCE = 35;
    static final double MAX_CAPACITY = 35;
    static final double MAX_ACCESS = 15;
    static final double MAX_FACILITIES = 15;
    static final double DISTANCE_CUTOFF_MINUTES = 60.0;

    public record Candidate(UUID id, String name, int availableCapacity, RoadAccessibility accessibility,
                            Set<ShelterFacility> facilities, FacilityStatus status, double travelMinutes) {
    }

    public record Ranked(Candidate candidate, double distancePoints, double capacityPoints,
                         double accessibilityPoints, double facilityPoints, double totalScore) {
    }

    public List<Ranked> rank(int peopleToShelter, List<Candidate> candidates) {
        int people = Math.max(1, peopleToShelter);
        List<Ranked> ranked = new ArrayList<>();
        for (Candidate c : candidates) {
            if (!c.status().canReceivePeople() || c.availableCapacity() <= 0
                    || c.accessibility() == RoadAccessibility.CUT_OFF
                    || Double.isInfinite(c.travelMinutes()) || Double.isNaN(c.travelMinutes())) {
                continue;
            }
            double distance = MAX_DISTANCE * (1.0 - Math.min(1.0, c.travelMinutes() / DISTANCE_CUTOFF_MINUTES));
            double capacity = MAX_CAPACITY * Math.min(1.0, (double) c.availableCapacity() / people);
            double access = switch (c.accessibility()) {
                case GOOD -> MAX_ACCESS;
                case LIMITED -> 10.0;
                case POOR -> 5.0;
                case CUT_OFF -> 0.0;
            };
            long matched = c.facilities().stream().filter(ShelterFacility.ESSENTIAL::contains).count();
            double facilities = MAX_FACILITIES * matched / ShelterFacility.ESSENTIAL.size();
            double total = distance + capacity + access + facilities;
            ranked.add(new Ranked(c, round2(distance), round2(capacity), round2(access),
                    round2(facilities), round2(total)));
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

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
