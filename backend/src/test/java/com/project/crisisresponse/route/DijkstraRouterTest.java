package com.project.crisisresponse.route;

import com.project.crisisresponse.route.graph.DijkstraRouter;
import com.project.crisisresponse.route.graph.RoadGraph;
import com.project.crisisresponse.route.graph.RoutingProfile;
import com.project.crisisresponse.route.graph.ShortestPathTree;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class DijkstraRouterTest {

    private final DijkstraRouter router = new DijkstraRouter();

    private final RoadGraph.Node a = node("A", 10.0, 80.0);
    private final RoadGraph.Node b = node("B", 11.0, 80.0);
    private final RoadGraph.Node c = node("C", 10.0, 81.0);
    private final RoadGraph.Node d = node("D", 11.0, 81.0);
    private final RoadGraph.Node isolated = node("E", 30.0, 30.0);

    private static RoadGraph.Node node(String name, double lat, double lon) {
        return new RoadGraph.Node(UUID.randomUUID(), name, lat, lon);
    }

    private static RoadGraph.RoadRecord road(String code, RoadGraph.Node from, RoadGraph.Node to, double minutes,
                                             RiskLevel risk, boolean bidirectional, RoadStatus status) {
        return new RoadGraph.RoadRecord(UUID.randomUUID(), code, from.id(), to.id(), minutes, minutes,
                status, risk, bidirectional);
    }

    /** A-B 10, B-D 10, A-C 5, C-D 20: the best way from A to D is via B (20 min) rather than via C (25 min). */
    private RoadGraph graph(RiskLevel riskOfAB, RoadStatus statusOfAB) {
        return RoadGraph.of(List.of(a, b, c, d, isolated), List.of(
                road("AB", a, b, 10, riskOfAB, true, statusOfAB),
                road("BD", b, d, 10, RiskLevel.LOW, true, RoadStatus.OPEN),
                road("AC", a, c, 5, RiskLevel.LOW, true, RoadStatus.OPEN),
                road("CD", c, d, 20, RiskLevel.LOW, true, RoadStatus.OPEN)), Set.of());
    }

    @Test
    void choosesTheFasterRoute() {
        ShortestPathTree tree = router.computeFrom(graph(RiskLevel.LOW, RoadStatus.OPEN), a.id(), RoutingProfile.AMBULANCE);

        ShortestPathTree.Path path = tree.pathTo(d.id()).orElseThrow();

        assertThat(path.nodeIds()).containsExactly(a.id(), b.id(), d.id());
        assertThat(path.minutes()).isCloseTo(20.0, within(1e-9));
        assertThat(path.distanceKm()).isCloseTo(20.0, within(1e-9));
        assertThat(path.edges()).hasSize(2);
    }

    @Test
    void blockedRoadForcesADetour() {
        ShortestPathTree tree = router.computeFrom(graph(RiskLevel.LOW, RoadStatus.BLOCKED), a.id(), RoutingProfile.AMBULANCE);

        ShortestPathTree.Path path = tree.pathTo(d.id()).orElseThrow();

        assertThat(path.nodeIds()).containsExactly(a.id(), c.id(), d.id());
        assertThat(path.minutes()).isCloseTo(25.0, within(1e-9));
    }

    @Test
    void extraBlockedRoadIdsActLikeBlockedRoadsWithoutChangingStoredData() {
        RoadGraph.RoadRecord ab = road("AB", a, b, 10, RiskLevel.LOW, true, RoadStatus.OPEN);
        RoadGraph graph = RoadGraph.of(List.of(a, b, c, d), List.of(
                ab,
                road("BD", b, d, 10, RiskLevel.LOW, true, RoadStatus.OPEN),
                road("AC", a, c, 5, RiskLevel.LOW, true, RoadStatus.OPEN),
                road("CD", c, d, 20, RiskLevel.LOW, true, RoadStatus.OPEN)), Set.of(ab.id()));

        ShortestPathTree.Path path = router.computeFrom(graph, a.id(), RoutingProfile.AMBULANCE)
                .pathTo(d.id()).orElseThrow();

        assertThat(path.nodeIds()).containsExactly(a.id(), c.id(), d.id());
    }

    @Test
    void riskPenaltyIsHigherForAmbulancesThanForRescueTeams() {
        RoadGraph graph = graph(RiskLevel.HIGH, RoadStatus.OPEN);

        // Ambulance: A-B costs 10 x 2.0 = 20, so A-B-D = 30 and the safer detour (25) wins.
        ShortestPathTree.Path ambulance = router.computeFrom(graph, a.id(), RoutingProfile.AMBULANCE)
                .pathTo(d.id()).orElseThrow();
        assertThat(ambulance.nodeIds()).containsExactly(a.id(), c.id(), d.id());
        assertThat(ambulance.minutes()).isCloseTo(25.0, within(1e-9));

        // Rescue team: A-B costs 10 x 1.4 = 14, so A-B-D = 24 and the direct way wins.
        ShortestPathTree.Path team = router.computeFrom(graph, a.id(), RoutingProfile.RESCUE_TEAM)
                .pathTo(d.id()).orElseThrow();
        assertThat(team.nodeIds()).containsExactly(a.id(), b.id(), d.id());
        assertThat(team.minutes()).isCloseTo(24.0, within(1e-9));
    }

    @Test
    void unreachableNodeHasNoPath() {
        ShortestPathTree tree = router.computeFrom(graph(RiskLevel.LOW, RoadStatus.OPEN), a.id(), RoutingProfile.AMBULANCE);

        assertThat(tree.reachable(isolated.id())).isFalse();
        assertThat(tree.pathTo(isolated.id())).isEmpty();
        assertThat(tree.minutesTo(isolated.id())).isInfinite();
    }

    @Test
    void sourceToItselfIsAZeroLengthPath() {
        ShortestPathTree tree = router.computeFrom(graph(RiskLevel.LOW, RoadStatus.OPEN), a.id(), RoutingProfile.AMBULANCE);

        Optional<ShortestPathTree.Path> path = tree.pathTo(a.id());

        assertThat(path).isPresent();
        assertThat(path.get().nodeIds()).containsExactly(a.id());
        assertThat(path.get().minutes()).isZero();
    }

    @Test
    void oneWayRoadCanOnlyBeUsedInItsDirection() {
        RoadGraph graph = RoadGraph.of(List.of(a, b), List.of(
                road("AB", a, b, 10, RiskLevel.LOW, false, RoadStatus.OPEN)), Set.of());

        assertThat(router.computeFrom(graph, a.id(), RoutingProfile.AMBULANCE).reachable(b.id())).isTrue();
        assertThat(router.computeFrom(graph, b.id(), RoutingProfile.AMBULANCE).reachable(a.id())).isFalse();
    }

    @Test
    void sourceOutsideTheGraphIsRejected() {
        assertThatThrownBy(() -> router.computeFrom(graph(RiskLevel.LOW, RoadStatus.OPEN),
                UUID.randomUUID(), RoutingProfile.AMBULANCE)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void nearestNodeSnapsACoordinateToTheClosestNode() {
        RoadGraph graph = graph(RiskLevel.LOW, RoadStatus.OPEN);

        assertThat(graph.nearestNode(10.1, 80.1).orElseThrow().name()).isEqualTo("A");
        assertThat(graph.nearestNode(10.9, 80.9).orElseThrow().name()).isEqualTo("D");
    }
}
