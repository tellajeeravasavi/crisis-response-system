package com.project.crisisresponse.zone;

import com.project.crisisresponse.incident.Severity;
import com.project.crisisresponse.zone.scoring.PriorityResult;
import com.project.crisisresponse.zone.scoring.PriorityScorer;
import com.project.crisisresponse.zone.scoring.ZoneScoringInput;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class PriorityScorerTest {

    private final PriorityScorer scorer = new PriorityScorer();

    @Test
    void worstCaseZoneIsCritical() {
        PriorityResult result = scorer.score(new ZoneScoringInput(
                Severity.CRITICAL, 8000, 1600, RoadAccessibility.CUT_OFF, 0, 0));

        assertThat(result.severityPoints()).isEqualTo(30.0);
        assertThat(result.accessibilityPoints()).isEqualTo(15.0);
        assertThat(result.facilityPoints()).isEqualTo(10.0);
        assertThat(result.totalScore()).isGreaterThanOrEqualTo(75.0);
        assertThat(result.priorityClass()).isEqualTo(PriorityClass.CRITICAL);
    }

    @Test
    void smallSafeZoneIsLow() {
        PriorityResult result = scorer.score(new ZoneScoringInput(
                Severity.LOW, 50, 2, RoadAccessibility.GOOD, 3, 2));

        assertThat(result.accessibilityPoints()).isEqualTo(0.0);
        assertThat(result.facilityPoints()).isEqualTo(0.0);
        assertThat(result.totalScore()).isLessThan(35.0);
        assertThat(result.priorityClass()).isEqualTo(PriorityClass.LOW);
    }

    @Test
    void documentedExampleZoneIsHigh() {
        // HIGH severity, 3,200 people of whom 540 are vulnerable, poor roads, 1 hospital and 1 shelter nearby.
        PriorityResult result = scorer.score(new ZoneScoringInput(
                Severity.HIGH, 3200, 540, RoadAccessibility.POOR, 1, 1));

        assertThat(result.severityPoints()).isEqualTo(21.0);
        assertThat(result.accessibilityPoints()).isEqualTo(10.0);
        assertThat(result.facilityPoints()).isEqualTo(5.0);
        assertThat(result.vulnerabilityPoints()).isCloseTo(14.06, within(0.01));
        assertThat(result.priorityClass()).isEqualTo(PriorityClass.HIGH);
    }

    @Test
    void breakdownAddsUpToTotal() {
        PriorityResult r = scorer.score(new ZoneScoringInput(
                Severity.MODERATE, 1200, 150, RoadAccessibility.LIMITED, 1, 0));

        double sum = r.severityPoints() + r.populationPoints() + r.vulnerabilityPoints()
                + r.accessibilityPoints() + r.facilityPoints();
        assertThat(r.totalScore()).isCloseTo(sum, within(0.011));
    }

    @Test
    void moreVulnerablePeopleRaiseTheScore() {
        double lower = scorer.score(new ZoneScoringInput(
                Severity.HIGH, 2000, 100, RoadAccessibility.LIMITED, 1, 1)).totalScore();
        double higher = scorer.score(new ZoneScoringInput(
                Severity.HIGH, 2000, 500, RoadAccessibility.LIMITED, 1, 1)).totalScore();

        assertThat(higher).isGreaterThan(lower);
    }

    @Test
    void worseRoadAccessRaisesTheScore() {
        double good = scorer.score(new ZoneScoringInput(
                Severity.HIGH, 2000, 200, RoadAccessibility.GOOD, 1, 1)).totalScore();
        double cutOff = scorer.score(new ZoneScoringInput(
                Severity.HIGH, 2000, 200, RoadAccessibility.CUT_OFF, 1, 1)).totalScore();

        assertThat(cutOff).isGreaterThan(good);
    }

    @Test
    void populationAndVulnerabilityFactorsAreCapped() {
        PriorityResult result = scorer.score(new ZoneScoringInput(
                Severity.LOW, 1_000_000, 500_000, RoadAccessibility.GOOD, 5, 5));

        assertThat(result.populationPoints()).isEqualTo(PriorityScorer.MAX_POPULATION);
        assertThat(result.vulnerabilityPoints()).isEqualTo(PriorityScorer.MAX_VULNERABILITY);
    }

    @Test
    void noVulnerablePeopleGivesZeroVulnerabilityPoints() {
        PriorityResult result = scorer.score(new ZoneScoringInput(
                Severity.MODERATE, 500, 0, RoadAccessibility.GOOD, 2, 2));

        assertThat(result.vulnerabilityPoints()).isEqualTo(0.0);
    }

    @Test
    void classificationThresholdsAreInclusive() {
        assertThat(scorer.classify(75.0)).isEqualTo(PriorityClass.CRITICAL);
        assertThat(scorer.classify(74.99)).isEqualTo(PriorityClass.HIGH);
        assertThat(scorer.classify(55.0)).isEqualTo(PriorityClass.HIGH);
        assertThat(scorer.classify(54.99)).isEqualTo(PriorityClass.MEDIUM);
        assertThat(scorer.classify(35.0)).isEqualTo(PriorityClass.MEDIUM);
        assertThat(scorer.classify(34.99)).isEqualTo(PriorityClass.LOW);
    }

    @Test
    void invalidInputIsRejected() {
        assertThatThrownBy(() -> scorer.score(new ZoneScoringInput(
                Severity.LOW, 0, 0, RoadAccessibility.GOOD, 0, 0)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> scorer.score(new ZoneScoringInput(
                Severity.LOW, 100, 150, RoadAccessibility.GOOD, 0, 0)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
