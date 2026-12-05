package com.project.crisisresponse.shelter;

import com.project.crisisresponse.allocation.engine.AllocationModel;
import com.project.crisisresponse.allocation.engine.DemandEstimator;
import com.project.crisisresponse.audit.AuditAction;
import com.project.crisisresponse.audit.AuditService;
import com.project.crisisresponse.common.FacilityStatus;
import com.project.crisisresponse.common.PageResponse;
import com.project.crisisresponse.common.SpecUtils;
import com.project.crisisresponse.exception.BusinessRuleException;
import com.project.crisisresponse.exception.ConflictException;
import com.project.crisisresponse.exception.ResourceNotFoundException;
import com.project.crisisresponse.route.RoadNetworkService;
import com.project.crisisresponse.route.graph.DijkstraRouter;
import com.project.crisisresponse.route.graph.RoadGraph;
import com.project.crisisresponse.route.graph.RoutingProfile;
import com.project.crisisresponse.route.graph.ShortestPathTree;
import com.project.crisisresponse.zone.AffectedZone;
import com.project.crisisresponse.zone.ZoneRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ShelterService {

    private static final String ENTITY = "Shelter";

    private final ShelterRepository repository;
    private final AuditService auditService;
    private final ZoneRepository zoneRepository;
    private final RoadNetworkService networkService;
    private final DijkstraRouter router;
    private final ShelterRanker ranker;
    private final DemandEstimator demandEstimator;

    public ShelterService(ShelterRepository repository, AuditService auditService, ZoneRepository zoneRepository,
                          RoadNetworkService networkService, DijkstraRouter router, ShelterRanker ranker,
                          DemandEstimator demandEstimator) {
        this.repository = repository;
        this.auditService = auditService;
        this.zoneRepository = zoneRepository;
        this.networkService = networkService;
        this.router = router;
        this.ranker = ranker;
        this.demandEstimator = demandEstimator;
    }

    @Transactional
    public ShelterDtos.Response create(ShelterDtos.Request r) {
        String name = r.name().trim();
        if (repository.existsByName(name)) {
            throw new ConflictException("A shelter named '" + name + "' already exists");
        }
        Shelter shelter = repository.save(new Shelter(name, r.latitude(), r.longitude(), r.totalCapacity(),
                r.availableCapacity(), r.roadAccessibility(), r.status(), facilitiesOf(r)));
        auditService.record(AuditAction.FACILITY_CREATED, ENTITY, shelter.getId(), "shelter=" + name);
        return ShelterDtos.Response.from(shelter);
    }

    @Transactional(readOnly = true)
    public PageResponse<ShelterDtos.Response> list(FacilityStatus status, String search, Pageable pageable) {
        Specification<Shelter> spec = Specification
                .where(SpecUtils.<Shelter>equal("status", status))
                .and(SpecUtils.<Shelter>containsIgnoreCase("name", search));
        return PageResponse.from(repository.findAll(spec, pageable).map(ShelterDtos.Response::from));
    }

    @Transactional(readOnly = true)
    public ShelterDtos.Response get(UUID id) {
        return ShelterDtos.Response.from(findOrThrow(id));
    }

    @Transactional
    public ShelterDtos.Response update(UUID id, ShelterDtos.Request r) {
        Shelter shelter = findOrThrow(id);
        String name = r.name().trim();
        if (repository.existsByNameAndIdNot(name, id)) {
            throw new ConflictException("A shelter named '" + name + "' already exists");
        }
        shelter.apply(name, r.latitude(), r.longitude(), r.totalCapacity(), r.availableCapacity(),
                r.roadAccessibility(), r.status(), facilitiesOf(r));
        auditService.record(AuditAction.FACILITY_UPDATED, ENTITY, id, "shelter=" + name);
        return ShelterDtos.Response.from(shelter);
    }

    @Transactional
    public ShelterDtos.Response updateCapacity(UUID id, ShelterDtos.CapacityRequest r) {
        Shelter shelter = findOrThrow(id);
        if (r.availableCapacity() > shelter.getTotalCapacity()) {
            throw new BusinessRuleException(
                    "Available capacity cannot exceed total capacity (" + shelter.getTotalCapacity() + ")");
        }
        shelter.updateCapacity(r.availableCapacity(), r.status());
        auditService.record(AuditAction.FACILITY_CAPACITY_CHANGED, ENTITY, id,
                shelter.getName() + ": available=" + r.availableCapacity() + ", status=" + shelter.getStatus());
        return ShelterDtos.Response.from(shelter);
    }

    @Transactional
    public void delete(UUID id) {
        Shelter shelter = findOrThrow(id);
        repository.delete(shelter);
        auditService.record(AuditAction.FACILITY_DELETED, ENTITY, id, "shelter=" + shelter.getName());
    }

    @Transactional(readOnly = true)
    public List<ShelterDtos.Recommendation> recommend(UUID zoneId, Integer limit) {
        AffectedZone zone = zoneRepository.findById(zoneId)
                .orElseThrow(() -> new ResourceNotFoundException("Zone", zoneId));
        RoadGraph graph = networkService.loadGraph(Set.of());
        if (graph.isEmpty()) {
            throw new BusinessRuleException("The road network has no nodes. Add nodes and roads first.");
        }
        AllocationModel.ZoneInfo info = AllocationModel.ZoneInfo.from(zone, zone.getIncident().getDisasterType(), 1);
        int people = demandEstimator.estimate(info).displaced();

        RoadGraph.Node zoneNode = graph.nearestNode(zone.getLatitude(), zone.getLongitude()).orElseThrow();
        ShortestPathTree tree = router.computeFrom(graph, zoneNode.id(), RoutingProfile.AMBULANCE);

        List<ShelterRanker.Candidate> candidates = new ArrayList<>();
        Map<UUID, Double> distances = new LinkedHashMap<>();
        for (Shelter s : repository.findAll()) {
            RoadGraph.Node node = graph.nearestNode(s.getLatitude(), s.getLongitude()).orElseThrow();
            if (!tree.reachable(node.id())) {
                continue;
            }
            candidates.add(new ShelterRanker.Candidate(s.getId(), s.getName(), s.getAvailableCapacity(),
                    s.getRoadAccessibility(), Set.copyOf(s.getFacilities()), s.getStatus(), tree.minutesTo(node.id())));
            distances.put(s.getId(), tree.distanceKmTo(node.id()));
        }

        List<ShelterRanker.Ranked> ranked = ranker.rank(people, candidates);
        Map<UUID, Shelter> byId = new LinkedHashMap<>();
        repository.findAll().forEach(s -> byId.put(s.getId(), s));

        int max = limit == null ? 3 : limit;
        List<ShelterDtos.Recommendation> result = new ArrayList<>();
        for (int i = 0; i < ranked.size() && i < max; i++) {
            ShelterRanker.Ranked r = ranked.get(i);
            Map<String, Double> breakdown = new LinkedHashMap<>();
            breakdown.put("distance", r.distancePoints());
            breakdown.put("capacity", r.capacityPoints());
            breakdown.put("accessibility", r.accessibilityPoints());
            breakdown.put("facilities", r.facilityPoints());
            int coverage = (int) Math.min(100, Math.round(100.0 * r.candidate().availableCapacity() / Math.max(1, people)));
            Set<ShelterFacility> facilities = byId.get(r.candidate().id()).getFacilities();
            result.add(new ShelterDtos.Recommendation(i + 1, r.candidate().id(), r.candidate().name(),
                    r.totalScore(), breakdown, Math.round(r.candidate().travelMinutes() * 10.0) / 10.0,
                    Math.round(distances.get(r.candidate().id()) * 10.0) / 10.0,
                    r.candidate().availableCapacity(), people, coverage, facilities.stream().sorted().toList()));
        }
        return result;
    }

    private Set<ShelterFacility> facilitiesOf(ShelterDtos.Request r) {
        return r.facilities() == null ? EnumSet.noneOf(ShelterFacility.class) : r.facilities();
    }

    private Shelter findOrThrow(UUID id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException(ENTITY, id));
    }
}
