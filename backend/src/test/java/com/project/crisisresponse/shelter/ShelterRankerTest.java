package com.project.crisisresponse.shelter;

import com.project.crisisresponse.common.FacilityStatus;
import com.project.crisisresponse.zone.RoadAccessibility;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class ShelterRankerTest {

    private final ShelterRanker ranker = new ShelterRanker();

    private ShelterRanker.Candidate shelter(String name, int free, RoadAccessibility access,
                                            Set<ShelterFacility> facilities, FacilityStatus status, double minutes) {
        return new ShelterRanker.Candidate(UUID.randomUUID(), name, free, access, facilities, status, minutes);
    }

    @Test
    void ranksByDistanceCapacityAccessAndFacilities() {
        ShelterRanker.Candidate good = shelter("Good", 500, RoadAccessibility.GOOD,
                EnumSet.of(ShelterFacility.WATER, ShelterFacility.FOOD, ShelterFacility.MEDICAL,
                        ShelterFacility.SANITATION, ShelterFacility.POWER),
                FacilityStatus.OPERATIONAL, 10);
        ShelterRanker.Candidate basic = shelter("Basic", 100, RoadAccessibility.POOR,
                EnumSet.of(ShelterFacility.WATER), FacilityStatus.OPERATIONAL, 5);

        List<ShelterRanker.Ranked> ranked = ranker.rank(400, List.of(basic, good));

        assertThat(ranked).extracting(r -> r.candidate().name()).containsExactly("Good", "Basic");
        assertThat(ranked.get(0).totalScore()).isCloseTo(94.17, within(0.01));
        assertThat(ranked.get(1).totalScore()).isCloseTo(48.83, within(0.01));
        assertThat(ranked.get(0).facilityPoints()).isCloseTo(15.0, within(0.01));
        assertThat(ranked.get(1).facilityPoints()).isCloseTo(3.0, within(0.01));
    }

    @Test
    void fullCutOffEmptyAndUnreachableSheltersAreExcluded() {
        Set<ShelterFacility> water = EnumSet.of(ShelterFacility.WATER);
        List<ShelterRanker.Ranked> ranked = ranker.rank(100, List.of(
                shelter("Full", 50, RoadAccessibility.GOOD, water, FacilityStatus.FULL, 5),
                shelter("Cut off", 50, RoadAccessibility.CUT_OFF, water, FacilityStatus.OPERATIONAL, 5),
                shelter("No places", 0, RoadAccessibility.GOOD, water, FacilityStatus.OPERATIONAL, 5),
                shelter("Unreachable", 50, RoadAccessibility.GOOD, water, FacilityStatus.OPERATIONAL,
                        Double.POSITIVE_INFINITY),
                shelter("Open", 50, RoadAccessibility.GOOD, water, FacilityStatus.OPERATIONAL, 5)));

        assertThat(ranked).extracting(r -> r.candidate().name()).containsExactly("Open");
    }

    @Test
    void biggerFreeCapacityScoresHigherWhenEverythingElseIsEqual() {
        Set<ShelterFacility> water = EnumSet.of(ShelterFacility.WATER);
        List<ShelterRanker.Ranked> ranked = ranker.rank(400, List.of(
                shelter("Small", 100, RoadAccessibility.GOOD, water, FacilityStatus.OPERATIONAL, 10),
                shelter("Large", 400, RoadAccessibility.GOOD, water, FacilityStatus.OPERATIONAL, 10)));

        assertThat(ranked.get(0).candidate().name()).isEqualTo("Large");
    }
}
