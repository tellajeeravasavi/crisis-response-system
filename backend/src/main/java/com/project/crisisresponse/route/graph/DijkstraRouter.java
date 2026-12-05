package com.project.crisisresponse.route.graph;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.UUID;

/**
 * Dijkstra's single-source shortest path with a binary-heap priority queue: O((V + E) log V).
 *
 * Why Dijkstra: edge weights (travel minutes) are never negative, and one run from a source
 * answers "how long to every hospital, shelter and zone" at once. A* would not help here:
 * the graph is small and a straight-line heuristic is not reliable for risk-adjusted time.
 */
@Component
public class DijkstraRouter {

    private record QueueEntry(UUID node, double cost) {
    }

    public ShortestPathTree computeFrom(RoadGraph graph, UUID source, RoutingProfile profile) {
        if (graph.node(source).isEmpty()) {
            throw new IllegalArgumentException("Source node is not part of the road graph");
        }
        Map<UUID, Double> minutes = new HashMap<>();
        Map<UUID, Double> distances = new HashMap<>();
        Map<UUID, RoadGraph.Edge> viaEdge = new HashMap<>();

        PriorityQueue<QueueEntry> queue = new PriorityQueue<>((a, b) -> Double.compare(a.cost(), b.cost()));
        minutes.put(source, 0.0);
        distances.put(source, 0.0);
        queue.add(new QueueEntry(source, 0.0));

        while (!queue.isEmpty()) {
            QueueEntry current = queue.poll();
            if (current.cost() > minutes.get(current.node())) {
                continue; // stale queue entry: a cheaper way to this node was already found
            }
            for (RoadGraph.Edge edge : graph.edgesFrom(current.node())) {
                double weight = edge.baseMinutes() * profile.multiplier(edge.risk());
                double candidate = current.cost() + weight;
                if (candidate < minutes.getOrDefault(edge.to(), Double.POSITIVE_INFINITY)) {
                    minutes.put(edge.to(), candidate);
                    distances.put(edge.to(), distances.get(current.node()) + edge.distanceKm());
                    viaEdge.put(edge.to(), edge);
                    queue.add(new QueueEntry(edge.to(), candidate));
                }
            }
        }
        return new ShortestPathTree(source, minutes, distances, viaEdge);
    }
}
