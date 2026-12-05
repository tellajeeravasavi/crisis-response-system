package com.project.crisisresponse.allocation.engine;

import com.project.crisisresponse.allocation.engine.AllocationModel.AllocationInput;
import com.project.crisisresponse.allocation.engine.AllocationModel.AllocationResult;
import com.project.crisisresponse.allocation.engine.AllocationModel.AmbulanceInfo;
import com.project.crisisresponse.allocation.engine.AllocationModel.HospitalInfo;
import com.project.crisisresponse.allocation.engine.AllocationModel.ResourceAssignment;
import com.project.crisisresponse.allocation.engine.AllocationModel.SupplyAssignment;
import com.project.crisisresponse.allocation.engine.AllocationModel.SupplyInfo;
import com.project.crisisresponse.allocation.engine.AllocationModel.ZoneAllocation;
import com.project.crisisresponse.allocation.engine.AllocationModel.ZoneInfo;
import com.project.crisisresponse.common.FacilityStatus;
import com.project.crisisresponse.hospital.HospitalRanker;
import com.project.crisisresponse.hospital.HospitalSpecialization;
import com.project.crisisresponse.incident.DisasterType;
import com.project.crisisresponse.incident.Severity;
import com.project.crisisresponse.resource.AmbulanceType;
import com.project.crisisresponse.resource.SupplyCategory;
import com.project.crisisresponse.route.RiskLevel;
import com.project.crisisresponse.route.RoadStatus;
import com.project.crisisresponse.route.graph.DijkstraRouter;
import com.project.crisisresponse.route.graph.RoadGraph;
import com.project.crisisresponse.shelter.ShelterRanker;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Uses a star-shaped network: a hub H joined to A, B, C, D and a hospital node HOS,
 * every road 10 minutes. Any two outer nodes are therefore exactly 20 minutes apart.
 */
class AllocationOptimizerTest {

    private final AllocationOptimizer optimizer = new AllocationOptimizer(new RuleBasedDemandEstimator(),
            new HospitalRanker(), new ShelterRanker(), new DijkstraRouter());

    private final RoadGraph.Node hub = new RoadGraph.Node(UUID.randomUUID(), "H", 10.05, 80.05);
    private final RoadGraph.Node a = new RoadGraph.Node(UUID.randomUUID(), "A", 10.0, 80.0);
    private final RoadGraph.Node b = new RoadGraph.Node(UUID.randomUUID(), "B", 10.0, 80.1);
    private final RoadGraph.Node c = new RoadGraph.Node(UUID.randomUUID(), "C", 10.1, 80.0);
    private final RoadGraph.Node d = new RoadGraph.Node(UUID.randomUUID(), "D", 10.1, 80.1);
    private final RoadGraph.Node hos = new RoadGraph.Node(UUID.randomUUID(), "HOS", 10.2, 80.2);
    private final RoadGraph.Node island = new RoadGraph.Node(UUID.randomUUID(), "ISLAND", 11.0, 81.0);

    private RoadGraph graph() {
        List<RoadGraph.RoadRecord> roads = new ArrayList<>();
        for (RoadGraph.Node outer : List.of(a, b, c, d, hos)) {
            roads.add(new RoadGraph.RoadRecord(UUID.randomUUID(), "H-" + outer.name(), hub.id(), outer.id(),
                    10, 10, RoadStatus.OPEN, RiskLevel.LOW, true));
        }
        return RoadGraph.of(List.of(hub, a, b, c, d, hos, island), roads, Set.of());
    }

    private AmbulanceInfo ambulance(String label, AmbulanceType type, RoadGraph.Node at) {
        return new AmbulanceInfo(UUID.randomUUID(), label, type, 4, at.latitude(), at.longitude());
    }

    private ZoneInfo zone(String name, RoadGraph.Node at, Severity severity, int medical, double score, int rank) {
        return TestFixtures.zone(name, at.latitude(), at.longitude(), 1000, 100, severity,
                DisasterType.FLOOD, medical, 0, 0, 0, score, rank);
    }

    private AllocationInput input(List<ZoneInfo> zones, List<AmbulanceInfo> ambulances,
                                  List<SupplyInfo> supplies, List<HospitalInfo> hospitals) {
        return new AllocationInput(zones, ambulances, List.of(), supplies, hospitals, List.of(), graph());
    }

    private ZoneAllocation allocationOf(AllocationResult result, String zoneName) {
        return result.zones().stream().filter(z -> z.zone().name().equals(zoneName)).findFirst().orElseThrow();
    }

    @Test
    void seriousZoneGetsTheAdvancedAmbulanceAndEveryZoneGetsOne() {
        AllocationResult result = optimizer.allocate(input(
                List.of(zone("Z1", c, Severity.CRITICAL, 25, 90, 1), zone("Z2", d, Severity.LOW, 25, 20, 2)),
                List.of(ambulance("AMB-BASIC", AmbulanceType.BASIC_LIFE_SUPPORT, a),
                        ambulance("AMB-ADV", AmbulanceType.ADVANCED_LIFE_SUPPORT, b)),
                List.of(), List.of()));

        // Both ambulances are 20 minutes from both zones, so suitability decides.
        assertThat(allocationOf(result, "Z1").ambulances()).extracting(ResourceAssignment::label)
                .containsExactly("AMB-ADV");
        assertThat(allocationOf(result, "Z2").ambulances()).extracting(ResourceAssignment::label)
                .containsExactly("AMB-BASIC");
    }

    @Test
    void aResourceIsNeverAssignedTwice() {
        AllocationResult result = optimizer.allocate(input(
                List.of(zone("Z1", c, Severity.HIGH, 75, 90, 1), zone("Z2", d, Severity.HIGH, 75, 80, 2)),
                List.of(ambulance("AMB-1", AmbulanceType.BASIC_LIFE_SUPPORT, a),
                        ambulance("AMB-2", AmbulanceType.BASIC_LIFE_SUPPORT, b),
                        ambulance("AMB-3", AmbulanceType.ADVANCED_LIFE_SUPPORT, a)),
                List.of(), List.of()));

        List<UUID> assigned = new ArrayList<>();
        result.zones().forEach(z -> z.ambulances().forEach(x -> assigned.add(x.resourceId())));

        assertThat(assigned).hasSize(3).doesNotHaveDuplicates();
    }

    @Test
    void whenAmbulancesAreScarceTheMostUrgentZoneIsServedAndTheOtherIsReported() {
        AllocationResult result = optimizer.allocate(input(
                List.of(zone("Z1", c, Severity.HIGH, 25, 90, 1), zone("Z2", d, Severity.HIGH, 25, 50, 2)),
                List.of(ambulance("AMB-ONLY", AmbulanceType.BASIC_LIFE_SUPPORT, a)),
                List.of(), List.of()));

        ZoneAllocation first = allocationOf(result, "Z1");
        ZoneAllocation second = allocationOf(result, "Z2");
        assertThat(first.ambulances()).hasSize(1);
        assertThat(second.ambulances()).isEmpty();
        assertThat(second.shortfall()).isTrue();
        assertThat(second.warnings()).anyMatch(w -> w.contains("Ambulance shortfall"));
        assertThat(second.estimatedResponseMinutes()).isNull();
    }

    @Test
    void baselineRoundKeepsALowerPriorityZoneFromBeingStarved() {
        // Z1 would like 3 ambulances, Z2 needs 1; only 3 exist. Pure greedy would give Z1 all of them.
        AllocationResult result = optimizer.allocate(input(
                List.of(zone("Z1", c, Severity.HIGH, 75, 90, 1), zone("Z2", d, Severity.HIGH, 25, 40, 2)),
                List.of(ambulance("AMB-1", AmbulanceType.BASIC_LIFE_SUPPORT, a),
                        ambulance("AMB-2", AmbulanceType.BASIC_LIFE_SUPPORT, b),
                        ambulance("AMB-3", AmbulanceType.BASIC_LIFE_SUPPORT, hos)),
                List.of(), List.of()));

        assertThat(allocationOf(result, "Z1").ambulances()).hasSize(2);
        assertThat(allocationOf(result, "Z2").ambulances()).hasSize(1);
        assertThat(allocationOf(result, "Z1").shortfall()).isTrue();
        assertThat(allocationOf(result, "Z2").ambulances().get(0).round()).isEqualTo(1);
    }

    @Test
    void routeAndResponseTimeComeFromTheShortestPath() {
        AllocationResult result = optimizer.allocate(input(
                List.of(zone("Z1", c, Severity.HIGH, 25, 90, 1)),
                List.of(ambulance("AMB-1", AmbulanceType.ADVANCED_LIFE_SUPPORT, b)),
                List.of(), List.of()));

        ZoneAllocation z1 = allocationOf(result, "Z1");
        assertThat(z1.responderRoute()).containsExactly(b.id(), hub.id(), c.id());
        assertThat(z1.ambulances().get(0).travelMinutes()).isEqualTo(20.0);
        assertThat(z1.estimatedResponseMinutes()).isEqualTo(25.0); // 20 travel + 5 dispatch
        assertThat(result.averageResponseMinutes()).isEqualTo(25.0);
        assertThat(result.worstResponseMinutes()).isEqualTo(25.0);
    }

    @Test
    void hospitalBedsAreSharedBetweenZonesWhileThePlanIsBuilt() {
        HospitalInfo hospital = new HospitalInfo(UUID.randomUUID(), "Only hospital", hos.latitude(), hos.longitude(),
                30, 5, HospitalSpecialization.GENERAL, true, FacilityStatus.OPERATIONAL);

        AllocationResult result = optimizer.allocate(input(
                List.of(zone("Z1", c, Severity.CRITICAL, 25, 90, 1), zone("Z2", d, Severity.LOW, 25, 20, 2)),
                List.of(ambulance("AMB-1", AmbulanceType.ADVANCED_LIFE_SUPPORT, a),
                        ambulance("AMB-2", AmbulanceType.BASIC_LIFE_SUPPORT, b)),
                List.of(), List.of(hospital)));

        // 30 free beds: the first zone takes 25, leaving 5 beds for 25 expected patients (20%).
        assertThat(allocationOf(result, "Z1").hospital().coveragePercent()).isEqualTo(100);
        assertThat(allocationOf(result, "Z2").hospital().coveragePercent()).isEqualTo(20);
        assertThat(allocationOf(result, "Z2").warnings()).anyMatch(w -> w.contains("Hospital beds cover only 20%"));
        assertThat(allocationOf(result, "Z1").evacuationRoute()).containsExactly(c.id(), hub.id(), hos.id());
    }

    @Test
    void unreachableZoneIsReportedInsteadOfFailing() {
        AllocationResult result = optimizer.allocate(input(
                List.of(zone("Island", island, Severity.CRITICAL, 25, 90, 1)),
                List.of(ambulance("AMB-1", AmbulanceType.BASIC_LIFE_SUPPORT, a)),
                List.of(), List.of()));

        ZoneAllocation stranded = allocationOf(result, "Island");
        assertThat(stranded.ambulances()).isEmpty();
        assertThat(stranded.shortfall()).isTrue();
        assertThat(stranded.warnings()).anyMatch(w -> w.contains("No responder could be assigned"));
        assertThat(result.averageResponseMinutes()).isNull();
    }

    @Test
    void suppliesAreDrawnPerCategoryAndStockThresholdWarningsAreRaised() {
        SupplyInfo iv = new SupplyInfo(UUID.randomUUID(), "IV Fluids", SupplyCategory.MEDICINE, 100, "bags", 30);
        SupplyInfo food = new SupplyInfo(UUID.randomUUID(), "Food", SupplyCategory.FOOD, 1000, "packets", 100);
        SupplyInfo water = new SupplyInfo(UUID.randomUUID(), "Water", SupplyCategory.WATER, 5000, "litres", 500);
        SupplyInfo kits = new SupplyInfo(UUID.randomUUID(), "Kits", SupplyCategory.FIRST_AID, 6, "kits", 5);

        ZoneInfo zone = TestFixtures.zone("Z1", c.latitude(), c.longitude(), 1000, 100, Severity.HIGH,
                DisasterType.FLOOD, 25, 0, 400, 1200, 90, 1);
        AllocationResult result = optimizer.allocate(input(List.of(zone),
                List.of(ambulance("AMB-1", AmbulanceType.BASIC_LIFE_SUPPORT, a)),
                List.of(iv, food, water, kits), List.of()));

        Map<SupplyCategory, Integer> totals = new TreeMap<>();
        for (SupplyAssignment s : allocationOf(result, "Z1").supplies()) {
            totals.merge(s.category(), s.quantity(), Integer::sum);
        }
        // 25 patients need 5 medical units: the biggest medical line (IV fluids, 100) supplies them.
        assertThat(totals.get(SupplyCategory.MEDICINE)).isEqualTo(5);
        assertThat(totals.get(SupplyCategory.FOOD)).isEqualTo(400);
        assertThat(totals.get(SupplyCategory.WATER)).isEqualTo(1200);
        assertThat(totals).doesNotContainKey(SupplyCategory.FIRST_AID);
        assertThat(result.warnings()).noneMatch(w -> w.contains("Kits"));
    }

    @Test
    void shortageOfSuppliesIsReported() {
        SupplyInfo kits = new SupplyInfo(UUID.randomUUID(), "Kits", SupplyCategory.FIRST_AID, 3, "kits", 5);

        AllocationResult result = optimizer.allocate(input(
                List.of(zone("Z1", c, Severity.HIGH, 25, 90, 1)),
                List.of(ambulance("AMB-1", AmbulanceType.BASIC_LIFE_SUPPORT, a)),
                List.of(kits), List.of()));

        ZoneAllocation z1 = allocationOf(result, "Z1");
        Set<String> names = new HashSet<>();
        z1.supplies().forEach(s -> names.add(s.name()));
        assertThat(names).containsExactly("Kits");
        assertThat(z1.warnings()).anyMatch(w -> w.contains("Shortage of medical supply"));
        assertThat(result.warnings()).anyMatch(w -> w.contains("Kits") && w.contains("minimum 5"));
    }
}
