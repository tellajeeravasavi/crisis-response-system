package com.project.crisisresponse.route;

import com.project.crisisresponse.exception.BusinessRuleException;
import com.project.crisisresponse.route.graph.DijkstraRouter;
import com.project.crisisresponse.route.graph.RoadGraph;
import com.project.crisisresponse.route.graph.RoutingProfile;
import com.project.crisisresponse.route.graph.ShortestPathTree;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class RouteService {

    static final String ALGORITHM = "DIJKSTRA";

    private final RoadNetworkService networkService;
    private final DijkstraRouter router;

    public RouteService(RoadNetworkService networkService, DijkstraRouter router) {
        this.networkService = networkService;
        this.router = router;
    }

    @Transactional(readOnly = true)
    public RouteDtos.RouteResponse recommend(RouteDtos.RouteRequest request) {
        RoadGraph graph = networkService.loadGraph(Set.of());
        if (graph.isEmpty()) {
            throw new BusinessRuleException("The road network has no nodes. Add nodes and roads first.");
        }
        RoutingProfile profile = request.vehicleType() == null ? RoutingProfile.AMBULANCE : request.vehicleType();
        RoadGraph.Node from = graph.nearestNode(request.fromLatitude(), request.fromLongitude()).orElseThrow();
        RoadGraph.Node to = graph.nearestNode(request.toLatitude(), request.toLongitude()).orElseThrow();

        ShortestPathTree tree = router.computeFrom(graph, from.id(), profile);
        Optional<ShortestPathTree.Path> path = tree.pathTo(to.id());
        if (path.isEmpty()) {
            return new RouteDtos.RouteResponse(false,
                    "No open road connects " + from.name() + " to " + to.name(),
                    profile, ALGORITHM, point(from), point(to), List.of(), List.of(), null, null);
        }

        List<RouteDtos.Point> points = new ArrayList<>();
        for (UUID nodeId : path.get().nodeIds()) {
            points.add(point(graph.node(nodeId).orElseThrow()));
        }
        List<RouteDtos.Segment> segments = new ArrayList<>();
        for (RoadGraph.Edge edge : path.get().edges()) {
            segments.add(new RouteDtos.Segment(edge.code(),
                    graph.node(edge.from()).orElseThrow().name(),
                    graph.node(edge.to()).orElseThrow().name(),
                    round1(edge.distanceKm()),
                    round1(edge.baseMinutes() * profile.multiplier(edge.risk())),
                    edge.risk()));
        }
        return new RouteDtos.RouteResponse(true, "Route found", profile, ALGORITHM, point(from), point(to),
                points, segments, round1(path.get().distanceKm()), round1(path.get().minutes()));
    }

    private RouteDtos.Point point(RoadGraph.Node node) {
        return new RouteDtos.Point(node.id(), node.name(), node.latitude(), node.longitude());
    }

    private double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
