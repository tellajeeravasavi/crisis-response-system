package com.project.crisisresponse.route;

import com.project.crisisresponse.audit.AuditAction;
import com.project.crisisresponse.audit.AuditService;
import com.project.crisisresponse.common.GeoUtils;
import com.project.crisisresponse.exception.BusinessRuleException;
import com.project.crisisresponse.exception.ConflictException;
import com.project.crisisresponse.exception.ResourceNotFoundException;
import com.project.crisisresponse.route.graph.RoadGraph;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class RoadNetworkService {

    /** Roads are longer than the straight line between their ends; 1.25 is a common detour factor. */
    private static final double DETOUR_FACTOR = 1.25;
    private static final double DEFAULT_SPEED_KMH = 40.0;

    private final RoadNodeRepository nodeRepository;
    private final RoadRepository roadRepository;
    private final AuditService auditService;

    public RoadNetworkService(RoadNodeRepository nodeRepository, RoadRepository roadRepository,
                              AuditService auditService) {
        this.nodeRepository = nodeRepository;
        this.roadRepository = roadRepository;
        this.auditService = auditService;
    }

    // ---------- graph for routing / allocation / simulation ----------

    @Transactional(readOnly = true)
    public RoadGraph loadGraph(Set<UUID> extraBlockedRoadIds) {
        List<RoadGraph.Node> nodes = nodeRepository.findAll().stream()
                .map(n -> new RoadGraph.Node(n.getId(), n.getName(), n.getLatitude(), n.getLongitude()))
                .toList();
        List<RoadGraph.RoadRecord> roads = roadRepository.findAll().stream()
                .map(r -> new RoadGraph.RoadRecord(r.getId(), r.getCode(), r.getSourceNodeId(),
                        r.getDestinationNodeId(), r.getDistanceKm(), r.getBaseTravelMinutes(),
                        r.getStatus(), r.getRiskLevel(), r.isBidirectional()))
                .toList();
        return RoadGraph.of(nodes, roads, extraBlockedRoadIds);
    }

    // ---------- read ----------

    @Transactional(readOnly = true)
    public RouteDtos.NetworkResponse network() {
        List<RoadNode> nodes = nodeRepository.findAll();
        Map<UUID, String> names = new HashMap<>();
        nodes.forEach(n -> names.put(n.getId(), n.getName()));
        return new RouteDtos.NetworkResponse(
                nodes.stream().sorted(Comparator.comparing(RoadNode::getName)).map(RouteDtos.NodeResponse::from).toList(),
                roadRepository.findAll().stream().sorted(Comparator.comparing(Road::getCode))
                        .map(r -> toResponse(r, names)).toList());
    }

    // ---------- nodes ----------

    @Transactional
    public RouteDtos.NodeResponse createNode(RouteDtos.NodeRequest request) {
        String name = request.name().trim();
        if (nodeRepository.existsByName(name)) {
            throw new ConflictException("A node named '" + name + "' already exists");
        }
        RoadNode node = nodeRepository.save(new RoadNode(name, request.latitude(), request.longitude()));
        auditService.record(AuditAction.NETWORK_CHANGED, "RoadNode", node.getId(), "created " + name);
        return RouteDtos.NodeResponse.from(node);
    }

    @Transactional
    public RouteDtos.NodeResponse updateNode(UUID id, RouteDtos.NodeRequest request) {
        RoadNode node = nodeRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Node", id));
        String name = request.name().trim();
        if (nodeRepository.existsByNameAndIdNot(name, id)) {
            throw new ConflictException("A node named '" + name + "' already exists");
        }
        node.apply(name, request.latitude(), request.longitude());
        auditService.record(AuditAction.NETWORK_CHANGED, "RoadNode", id, "updated " + name);
        return RouteDtos.NodeResponse.from(node);
    }

    @Transactional
    public void deleteNode(UUID id) {
        RoadNode node = nodeRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Node", id));
        if (roadRepository.existsBySourceNodeIdOrDestinationNodeId(id, id)) {
            throw new ConflictException("Node '" + node.getName() + "' is used by roads; delete those roads first");
        }
        nodeRepository.delete(node);
        auditService.record(AuditAction.NETWORK_CHANGED, "RoadNode", id, "deleted " + node.getName());
    }

    // ---------- roads ----------

    @Transactional
    public RouteDtos.RoadResponse createRoad(RouteDtos.RoadRequest request) {
        String code = normalizeCode(request.code());
        if (roadRepository.existsByCode(code)) {
            throw new ConflictException("A road with code " + code + " already exists");
        }
        RoadNode source = findNode(request.sourceNodeId());
        RoadNode destination = findNode(request.destinationNodeId());
        assertNoDuplicateConnection(source.getId(), destination.getId());

        Road road = roadRepository.save(buildRoad(null, code, request, source, destination));
        auditService.record(AuditAction.NETWORK_CHANGED, "Road", road.getId(), "created " + code);
        return toResponse(road, namesOf(source, destination));
    }

    @Transactional
    public RouteDtos.RoadResponse updateRoad(UUID id, RouteDtos.RoadRequest request) {
        Road road = roadRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Road", id));
        String code = normalizeCode(request.code());
        if (roadRepository.existsByCodeAndIdNot(code, id)) {
            throw new ConflictException("A road with code " + code + " already exists");
        }
        RoadNode source = findNode(request.sourceNodeId());
        RoadNode destination = findNode(request.destinationNodeId());
        boolean sameEnds = road.getSourceNodeId().equals(source.getId())
                && road.getDestinationNodeId().equals(destination.getId());
        if (!sameEnds) {
            assertNoDuplicateConnection(source.getId(), destination.getId());
        }
        Road updated = buildRoad(road, code, request, source, destination);
        auditService.record(AuditAction.NETWORK_CHANGED, "Road", id, "updated " + code);
        return toResponse(updated, namesOf(source, destination));
    }

    @Transactional
    public void deleteRoad(UUID id) {
        Road road = roadRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Road", id));
        roadRepository.delete(road);
        auditService.record(AuditAction.NETWORK_CHANGED, "Road", id, "deleted " + road.getCode());
    }

    @Transactional
    public RouteDtos.RoadResponse changeRoadStatus(UUID id, RoadStatus status) {
        Road road = roadRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Road", id));
        RoadStatus before = road.getStatus();
        road.setStatus(status);
        auditService.record(AuditAction.ROAD_STATUS_CHANGED, "Road", id,
                road.getCode() + ": " + before + " -> " + status);
        Map<UUID, String> names = new HashMap<>();
        nodeRepository.findAllById(List.of(road.getSourceNodeId(), road.getDestinationNodeId()))
                .forEach(n -> names.put(n.getId(), n.getName()));
        return toResponse(road, names);
    }

    // ---------- helpers ----------

    private Road buildRoad(Road existing, String code, RouteDtos.RoadRequest request,
                           RoadNode source, RoadNode destination) {
        double straight = GeoUtils.haversineKm(source.getLatitude(), source.getLongitude(),
                destination.getLatitude(), destination.getLongitude());
        double distance = request.distanceKm() != null ? request.distanceKm()
                : Math.max(0.01, round2(straight * DETOUR_FACTOR));
        double minutes = request.baseTravelMinutes() != null ? request.baseTravelMinutes()
                : Math.max(0.1, round2(distance / DEFAULT_SPEED_KMH * 60.0));
        RoadStatus status = request.status() == null ? RoadStatus.OPEN : request.status();
        RiskLevel risk = request.riskLevel() == null ? RiskLevel.LOW : request.riskLevel();
        boolean bidirectional = request.bidirectional() == null || request.bidirectional();

        if (existing == null) {
            return new Road(code, request.name(), source.getId(), destination.getId(), distance, minutes,
                    status, risk, bidirectional);
        }
        existing.apply(code, request.name(), source.getId(), destination.getId(), distance, minutes,
                status, risk, bidirectional);
        return existing;
    }

    private void assertNoDuplicateConnection(UUID sourceId, UUID destinationId) {
        if (sourceId.equals(destinationId)) {
            throw new BusinessRuleException("A road must connect two different nodes");
        }
        if (roadRepository.existsBySourceNodeIdAndDestinationNodeId(sourceId, destinationId)
                || roadRepository.existsBySourceNodeIdAndDestinationNodeId(destinationId, sourceId)) {
            throw new ConflictException("These two nodes are already connected by a road");
        }
    }

    private RoadNode findNode(UUID id) {
        return nodeRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Node", id));
    }

    private Map<UUID, String> namesOf(RoadNode source, RoadNode destination) {
        Map<UUID, String> names = new HashMap<>();
        names.put(source.getId(), source.getName());
        names.put(destination.getId(), destination.getName());
        return names;
    }

    private RouteDtos.RoadResponse toResponse(Road r, Map<UUID, String> names) {
        return new RouteDtos.RoadResponse(r.getId(), r.getCode(), r.getName(),
                r.getSourceNodeId(), names.get(r.getSourceNodeId()),
                r.getDestinationNodeId(), names.get(r.getDestinationNodeId()),
                r.getDistanceKm(), r.getBaseTravelMinutes(), r.getStatus(), r.getRiskLevel(), r.isBidirectional());
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
