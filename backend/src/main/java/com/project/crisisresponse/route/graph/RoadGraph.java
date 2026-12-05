package com.project.crisisresponse.route.graph;

import com.project.crisisresponse.common.GeoUtils;
import com.project.crisisresponse.route.RiskLevel;
import com.project.crisisresponse.route.RoadStatus;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Immutable directed graph built from the road network. Blocked roads are left out,
 * so every route found is feasible by construction. A bidirectional road becomes two edges.
 */
public final class RoadGraph {

    public record Node(UUID id, String name, double latitude, double longitude) {
    }

    public record Edge(UUID roadId, String code, UUID from, UUID to,
                       double distanceKm, double baseMinutes, RiskLevel risk) {
    }

    /** Plain description of a road, decoupled from the JPA entity. */
    public record RoadRecord(UUID id, String code, UUID sourceNodeId, UUID destinationNodeId,
                             double distanceKm, double baseMinutes, RoadStatus status,
                             RiskLevel risk, boolean bidirectional) {
    }

    private final Map<UUID, Node> nodes;
    private final Map<UUID, List<Edge>> adjacency;

    private RoadGraph(Map<UUID, Node> nodes, Map<UUID, List<Edge>> adjacency) {
        this.nodes = nodes;
        this.adjacency = adjacency;
    }

    /**
     * @param extraBlockedRoadIds roads to treat as blocked in addition to those stored as BLOCKED
     *                            (this is how the what-if simulation blocks a road without touching data)
     */
    public static RoadGraph of(Collection<Node> nodeList, Collection<RoadRecord> roads,
                               Set<UUID> extraBlockedRoadIds) {
        Map<UUID, Node> nodes = new LinkedHashMap<>();
        Map<UUID, List<Edge>> adjacency = new HashMap<>();
        for (Node node : nodeList) {
            nodes.put(node.id(), node);
            adjacency.put(node.id(), new ArrayList<>());
        }
        for (RoadRecord road : roads) {
            if (road.status() == RoadStatus.BLOCKED || extraBlockedRoadIds.contains(road.id())) {
                continue;
            }
            if (!nodes.containsKey(road.sourceNodeId()) || !nodes.containsKey(road.destinationNodeId())) {
                continue;
            }
            adjacency.get(road.sourceNodeId()).add(new Edge(road.id(), road.code(), road.sourceNodeId(),
                    road.destinationNodeId(), road.distanceKm(), road.baseMinutes(), road.risk()));
            if (road.bidirectional()) {
                adjacency.get(road.destinationNodeId()).add(new Edge(road.id(), road.code(), road.destinationNodeId(),
                        road.sourceNodeId(), road.distanceKm(), road.baseMinutes(), road.risk()));
            }
        }
        return new RoadGraph(Collections.unmodifiableMap(nodes), adjacency);
    }

    public boolean isEmpty() {
        return nodes.isEmpty();
    }

    public Collection<Node> nodes() {
        return nodes.values();
    }

    public Optional<Node> node(UUID id) {
        return Optional.ofNullable(nodes.get(id));
    }

    public List<Edge> edgesFrom(UUID nodeId) {
        return adjacency.getOrDefault(nodeId, List.of());
    }

    /** Snaps a coordinate to the closest node (straight-line distance). O(N). */
    public Optional<Node> nearestNode(double latitude, double longitude) {
        Node best = null;
        double bestDistance = Double.POSITIVE_INFINITY;
        for (Node node : nodes.values()) {
            double distance = GeoUtils.haversineKm(latitude, longitude, node.latitude(), node.longitude());
            if (distance < bestDistance) {
                bestDistance = distance;
                best = node;
            }
        }
        return Optional.ofNullable(best);
    }
}
