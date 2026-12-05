package com.project.crisisresponse.responseplan;

import com.fasterxml.jackson.core.type.TypeReference;
import com.project.crisisresponse.common.JsonSupport;
import com.project.crisisresponse.route.RoadNode;
import com.project.crisisresponse.route.RoadNodeRepository;
import com.project.crisisresponse.route.RouteDtos;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Entity -> DTO conversion for plans. Must be called inside a transaction (items are lazy). */
@Component
public class PlanMapper {

    private static final TypeReference<List<UUID>> UUID_LIST = new TypeReference<>() { };
    private static final TypeReference<List<String>> STRING_LIST = new TypeReference<>() { };

    private final JsonSupport json;
    private final RoadNodeRepository nodeRepository;

    public PlanMapper(JsonSupport json, RoadNodeRepository nodeRepository) {
        this.json = json;
        this.nodeRepository = nodeRepository;
    }

    public ResponsePlanDtos.Summary toSummary(ResponsePlan plan) {
        return new ResponsePlanDtos.Summary(plan.getId(), plan.getIncidentId(), plan.getVersion(), plan.getStatus(),
                plan.getAlgorithm(), plan.getGeneratedByName(), plan.getCreatedAt(), plan.getApprovedByName(),
                plan.getApprovedAt(), plan.getZonesCount(), plan.getShortfallZones(),
                plan.getAverageResponseMinutes(), plan.getWorstResponseMinutes());
    }

    public ResponsePlanDtos.Plan toPlan(ResponsePlan plan) {
        Set<UUID> nodeIds = new HashSet<>();
        for (ResponsePlanItem item : plan.getItems()) {
            nodeIds.addAll(json.read(item.getResponderRouteNodes(), UUID_LIST, List.of()));
            nodeIds.addAll(json.read(item.getEvacuationRouteNodes(), UUID_LIST, List.of()));
        }
        Map<UUID, RoadNode> nodes = new HashMap<>();
        nodeRepository.findAllById(nodeIds).forEach(n -> nodes.put(n.getId(), n));

        List<ResponsePlanDtos.Item> items = new ArrayList<>();
        for (ResponsePlanItem item : plan.getItems()) {
            items.add(toItem(item, nodes));
        }
        return new ResponsePlanDtos.Plan(toSummary(plan), json.read(plan.getWarningsJson(), STRING_LIST, List.of()), items);
    }

    private ResponsePlanDtos.Item toItem(ResponsePlanItem item, Map<UUID, RoadNode> nodes) {
        List<ResponsePlanDtos.Assignment> ambulances = new ArrayList<>();
        List<ResponsePlanDtos.Assignment> teams = new ArrayList<>();
        List<ResponsePlanDtos.SupplyLine> supplies = new ArrayList<>();
        for (PlanAssignment a : item.getAssignments()) {
            switch (a.getType()) {
                case AMBULANCE -> ambulances.add(toAssignment(a));
                case RESCUE_TEAM -> teams.add(toAssignment(a));
                case SUPPLY -> supplies.add(new ResponsePlanDtos.SupplyLine(a.getResourceId(), a.getLabel(),
                        categoryOf(a), a.getQuantity(), unitOf(a)));
            }
        }
        ambulances.sort((x, y) -> Double.compare(nullToZero(x.travelMinutes()), nullToZero(y.travelMinutes())));
        teams.sort((x, y) -> Double.compare(nullToZero(x.travelMinutes()), nullToZero(y.travelMinutes())));

        ResponsePlanDtos.Facility hospital = item.getHospitalId() == null ? null
                : new ResponsePlanDtos.Facility(item.getHospitalId(), item.getHospitalName(), item.getHospitalScore(),
                item.getHospitalCoveragePercent(), item.getHospitalTravelMinutes());
        ResponsePlanDtos.Facility shelter = item.getShelterId() == null ? null
                : new ResponsePlanDtos.Facility(item.getShelterId(), item.getShelterName(), item.getShelterScore(),
                item.getShelterCoveragePercent(), item.getShelterTravelMinutes());

        return new ResponsePlanDtos.Item(item.getId(), item.getZoneId(), item.getZoneName(), item.getZoneRank(),
                item.getPriorityScore(), item.getPriorityClass(),
                new ResponsePlanDtos.Demand(item.getRequiredAmbulances(), item.getRequiredRescueTeams(),
                        item.getRequiredMedicalUnits()),
                ambulances, teams, supplies, hospital, shelter, item.getEstimatedResponseMinutes(),
                points(json.read(item.getResponderRouteNodes(), UUID_LIST, List.of()), nodes),
                points(json.read(item.getEvacuationRouteNodes(), UUID_LIST, List.of()), nodes),
                json.read(item.getWarningsJson(), STRING_LIST, List.of()));
    }

    private ResponsePlanDtos.Assignment toAssignment(PlanAssignment a) {
        return new ResponsePlanDtos.Assignment(a.getResourceId(), a.getLabel(), a.getDetail(),
                a.getTravelMinutes(), a.getScore(), a.getAllocationRound());
    }

    /** The detail column of a supply assignment holds "CATEGORY|unit". */
    private String categoryOf(PlanAssignment a) {
        String detail = a.getDetail();
        int bar = detail == null ? -1 : detail.indexOf('|');
        return bar < 0 ? (detail == null ? "" : detail) : detail.substring(0, bar);
    }

    private String unitOf(PlanAssignment a) {
        String detail = a.getDetail();
        int bar = detail == null ? -1 : detail.indexOf('|');
        return bar < 0 ? "" : detail.substring(bar + 1);
    }

    private List<RouteDtos.Point> points(List<UUID> ids, Map<UUID, RoadNode> nodes) {
        List<RouteDtos.Point> points = new ArrayList<>();
        for (UUID id : ids) {
            RoadNode node = nodes.get(id);
            if (node != null) {
                points.add(new RouteDtos.Point(id, node.getName(), node.getLatitude(), node.getLongitude()));
            }
        }
        return points;
    }

    private double nullToZero(Double value) {
        return value == null ? 0.0 : value;
    }
}
