package com.project.crisisresponse.allocation.engine;

import com.project.crisisresponse.allocation.engine.AllocationModel.ZoneDemand;
import com.project.crisisresponse.incident.DisasterType;
import com.project.crisisresponse.incident.Severity;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RuleBasedDemandEstimatorTest {

    private final RuleBasedDemandEstimator estimator = new RuleBasedDemandEstimator();

    @Test
    void usesTheEnteredRequirementsWhenTheyAreLarge() {
        ZoneDemand demand = estimator.estimate(TestFixtures.zone("Z", 0, 0, 3200, 540, Severity.HIGH,
                DisasterType.FLOOD, 120, 80, 3200, 9600, 70, 1));

        assertThat(demand.patients()).isEqualTo(120);
        assertThat(demand.ambulances()).isEqualTo(5);          // ceil(120 / 25)
        assertThat(demand.rescueTeams()).isEqualTo(2);         // ceil(80 / 40)
        assertThat(demand.medicalSupplyUnits()).isEqualTo(24); // ceil(120 / 5)
        assertThat(demand.displaced()).isEqualTo(960);         // 30% of 3,200 (more than the 540 vulnerable)
        assertThat(demand.foodUnits()).isEqualTo(3200);
        assertThat(demand.waterUnits()).isEqualTo(9600);
    }

    @Test
    void derivesAMinimumDemandWhenNothingWasEntered() {
        ZoneDemand demand = estimator.estimate(TestFixtures.zone("Z", 0, 0, 100, 0, Severity.LOW,
                DisasterType.FLOOD, 0, 0, 0, 0, 20, 1));

        assertThat(demand.patients()).isEqualTo(1);            // 0.5% of 100, rounded up
        assertThat(demand.ambulances()).isEqualTo(1);
        assertThat(demand.rescueTeams()).isZero();
        assertThat(demand.medicalSupplyUnits()).isEqualTo(1);
        assertThat(demand.displaced()).isEqualTo(30);
    }

    @Test
    void vulnerablePeopleRaiseTheNumberOfExpectedPatients() {
        ZoneDemand demand = estimator.estimate(TestFixtures.zone("Z", 0, 0, 5000, 2000, Severity.HIGH,
                DisasterType.CYCLONE, 0, 0, 0, 0, 60, 1));

        assertThat(demand.patients()).isEqualTo(200);          // 10% of 2,000 vulnerable
        assertThat(demand.displaced()).isEqualTo(2000);        // vulnerable people exceed 30% of 5,000 (1,500)
    }

    @Test
    void displacedNeverExceedsThePopulation() {
        ZoneDemand demand = estimator.estimate(TestFixtures.zone("Z", 0, 0, 10, 10, Severity.CRITICAL,
                DisasterType.EARTHQUAKE, 0, 0, 0, 0, 80, 1));

        assertThat(demand.displaced()).isEqualTo(10);
    }
}
