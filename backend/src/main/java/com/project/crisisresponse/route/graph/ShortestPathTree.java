package com.project.crisisresponse.route.graph;

import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Result of one Dijkstra run: the cheapest way from one node to every reachable node. */
public final class ShortestPathTree {

    public record Path(List<UUID> nodeIds, List<RoadGraph.Edge> edges, double minutes, double distanceKm) {
    }

    private final UUID source;
    private final Map<UUID, Double> minutes;
    private final Map<UUID, Double> distances;
    private final Map<UUID, RoadGraph.Edge> viaEdge;

    ShortestPathTree(UUID source, Map<UUID, Double> minutes, Map<UUID, Double> distances,
                     Map<UUID, RoadGraph.Edge> viaEdge) {
        this.source = source;
        this.minutes = minutes;
        this.distances = distances;
        this.viaEdge = viaEdge;
    }

    public UUID source() {
        return source;
    }

    public boolean reachable(UUID target) {
        return minutes.containsKey(target);
    }

    /** Risk-adjusted travel time; infinity when the node cannot be reached. */
    public double minutesTo(UUID target) {
        return minutes.getOrDefault(target, Double.POSITIVE_INFINITY);
    }

    public double distanceKmTo(UUID target) {
        return distances.getOrDefault(target, Double.POSITIVE_INFINITY);
    }

    public Optional<Path> pathTo(UUID target) {
        if (!reachable(target)) {
            return Optional.empty();
        }
        LinkedList<UUID> nodeIds = new LinkedList<>();
        LinkedList<RoadGraph.Edge> edges = new LinkedList<>();
        UUID current = target;
        nodeIds.addFirst(current);
        while (!current.equals(source)) {
            RoadGraph.Edge edge = viaEdge.get(current);
            edges.addFirst(edge);
            current = edge.from();
            nodeIds.addFirst(current);
        }
        return Optional.of(new Path(List.copyOf(nodeIds), List.copyOf(edges),
                minutes.get(target), distances.get(target)));
    }
}
