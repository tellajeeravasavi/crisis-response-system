package com.project.crisisresponse.hospital;

import com.project.crisisresponse.common.FacilityStatus;
import com.project.crisisresponse.incident.DisasterType;
import com.project.crisisresponse.incident.Severity;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class HospitalRankerTest {

    private final HospitalRanker ranker = new HospitalRanker();
    private final HospitalRanker.Need earthquake = new HospitalRanker.Need(DisasterType.EARTHQUAKE, Severity.CRITICAL, 20);

    private HospitalRanker.Candidate hospital(String name, int beds, int icu, HospitalSpecialization specialization,
                                              boolean accessible, FacilityStatus status, double minutes) {
        return new HospitalRanker.Candidate(UUID.randomUUID(), name, beds, icu, specialization, accessible, status, minutes);
    }

    @Test
    void ranksByCombinedScoreNotJustDistance() {
        HospitalRanker.Candidate trauma = hospital("Trauma", 100, 10, HospitalSpecialization.TRAUMA, true,
                FacilityStatus.OPERATIONAL, 10);
        HospitalRanker.Candidate nearGeneral = hospital("Near general", 5, 0, HospitalSpecialization.GENERAL, true,
                FacilityStatus.OPERATIONAL, 5);

        List<HospitalRanker.Ranked> ranked = ranker.rank(earthquake, List.of(nearGeneral, trauma));

        // The nearer hospital loses: it has few beds, no ICU and the wrong specialization.
        assertThat(ranked).extracting(r -> r.candidate().name()).containsExactly("Trauma", "Near general");
        assertThat(ranked.get(0).capacityPoints()).isCloseTo(30.0, within(0.01));
        assertThat(ranked.get(0).icuPoints()).isCloseTo(20.0, within(0.01));
        assertThat(ranked.get(0).specializationPoints()).isCloseTo(15.0, within(0.01));
        assertThat(ranked.get(0).totalScore()).isCloseTo(95.83, within(0.01));
        assertThat(ranked.get(1).totalScore()).isCloseTo(49.42, within(0.01));
    }

    @Test
    void closedFullEmptyAndUnreachableHospitalsAreNotCandidates() {
        List<HospitalRanker.Ranked> ranked = ranker.rank(earthquake, List.of(
                hospital("Closed", 50, 5, HospitalSpecialization.TRAUMA, true, FacilityStatus.CLOSED, 5),
                hospital("Full", 50, 5, HospitalSpecialization.TRAUMA, true, FacilityStatus.FULL, 5),
                hospital("No beds", 0, 0, HospitalSpecialization.TRAUMA, true, FacilityStatus.OPERATIONAL, 5),
                hospital("Unreachable", 50, 5, HospitalSpecialization.TRAUMA, true, FacilityStatus.OPERATIONAL,
                        Double.POSITIVE_INFINITY),
                hospital("Good", 50, 5, HospitalSpecialization.TRAUMA, true, FacilityStatus.OPERATIONAL, 5)));

        assertThat(ranked).extracting(r -> r.candidate().name()).containsExactly("Good");
    }

    @Test
    void limitedHospitalKeepsOnlySeventyPercentOfCapacityAndIcuPoints() {
        HospitalRanker.Ranked limited = ranker.rank(earthquake, List.of(
                hospital("Limited", 100, 10, HospitalSpecialization.TRAUMA, true, FacilityStatus.LIMITED, 10))).get(0);

        assertThat(limited.capacityPoints()).isCloseTo(21.0, within(0.01));
        assertThat(limited.icuPoints()).isCloseTo(14.0, within(0.01));
        assertThat(limited.totalScore()).isCloseTo(80.83, within(0.01));
    }

    @Test
    void hospitalWithoutAmbulanceAccessGetsNoAccessibilityPoints() {
        HospitalRanker.Ranked ranked = ranker.rank(earthquake, List.of(
                hospital("Hard to reach", 100, 10, HospitalSpecialization.TRAUMA, false,
                        FacilityStatus.OPERATIONAL, 10))).get(0);

        assertThat(ranked.accessibilityPoints()).isZero();
    }

    @Test
    void burnsUnitIsPreferredForFire() {
        HospitalRanker.Need fire = new HospitalRanker.Need(DisasterType.FIRE, Severity.HIGH, 10);

        List<HospitalRanker.Ranked> ranked = ranker.rank(fire, List.of(
                hospital("General", 50, 5, HospitalSpecialization.GENERAL, true, FacilityStatus.OPERATIONAL, 10),
                hospital("Burns", 50, 5, HospitalSpecialization.BURNS, true, FacilityStatus.OPERATIONAL, 10)));

        assertThat(ranked.get(0).candidate().name()).isEqualTo("Burns");
    }

    @Test
    void identicalHospitalsAreOrderedByName() {
        List<HospitalRanker.Ranked> ranked = ranker.rank(earthquake, List.of(
                hospital("Beta", 50, 5, HospitalSpecialization.TRAUMA, true, FacilityStatus.OPERATIONAL, 10),
                hospital("Alpha", 50, 5, HospitalSpecialization.TRAUMA, true, FacilityStatus.OPERATIONAL, 10)));

        assertThat(ranked).extracting(r -> r.candidate().name()).containsExactly("Alpha", "Beta");
    }

    @Test
    void icuBedsAreOnlyExpectedForSeriousZones() {
        assertThat(HospitalRanker.icuNeeded(Severity.HIGH, 20)).isEqualTo(2);
        assertThat(HospitalRanker.icuNeeded(Severity.CRITICAL, 1)).isEqualTo(1);
        assertThat(HospitalRanker.icuNeeded(Severity.MODERATE, 100)).isZero();
        assertThat(HospitalRanker.icuNeeded(Severity.LOW, 100)).isZero();
    }
}
