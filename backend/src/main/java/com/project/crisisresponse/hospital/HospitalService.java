package com.project.crisisresponse.hospital;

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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class HospitalService {

    private static final String ENTITY = "Hospital";

    private final HospitalRepository repository;
    private final AuditService auditService;
    private final ZoneRepository zoneRepository;
    private final RoadNetworkService networkService;
    private final DijkstraRouter router;
    private final HospitalRanker ranker;
    private final DemandEstimator demandEstimator;

    public HospitalService(HospitalRepository repository, AuditService auditService, ZoneRepository zoneRepository,
                           RoadNetworkService networkService, DijkstraRouter router, HospitalRanker ranker,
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
    public HospitalDtos.Response create(HospitalDtos.Request r) {
        String name = r.name().trim();
        if (repository.existsByName(name)) {
            throw new ConflictException("A hospital named '" + name + "' already exists");
        }
        Hospital hospital = repository.save(new Hospital(name, r.latitude(), r.longitude(), r.totalBeds(),
                r.availableBeds(), r.icuBeds(), r.availableIcuBeds(), r.emergencyCapacity(),
                r.specialization(), r.ambulanceAccessible(), r.status()));
        auditService.record(AuditAction.FACILITY_CREATED, ENTITY, hospital.getId(), "hospital=" + name);
        return HospitalDtos.Response.from(hospital);
    }

    @Transactional(readOnly = true)
    public PageResponse<HospitalDtos.Response> list(FacilityStatus status, HospitalSpecialization specialization,
                                                    String search, Pageable pageable) {
        Specification<Hospital> spec = Specification
                .where(SpecUtils.<Hospital>equal("status", status))
                .and(SpecUtils.<Hospital>equal("specialization", specialization))
                .and(SpecUtils.<Hospital>containsIgnoreCase("name", search));
        return PageResponse.from(repository.findAll(spec, pageable).map(HospitalDtos.Response::from));
    }

    @Transactional(readOnly = true)
    public HospitalDtos.Response get(UUID id) {
        return HospitalDtos.Response.from(findOrThrow(id));
    }

    @Transactional
    public HospitalDtos.Response update(UUID id, HospitalDtos.Request r) {
        Hospital hospital = findOrThrow(id);
        String name = r.name().trim();
        if (repository.existsByNameAndIdNot(name, id)) {
            throw new ConflictException("A hospital named '" + name + "' already exists");
        }
        hospital.apply(name, r.latitude(), r.longitude(), r.totalBeds(), r.availableBeds(), r.icuBeds(),
                r.availableIcuBeds(), r.emergencyCapacity(), r.specialization(), r.ambulanceAccessible(), r.status());
        auditService.record(AuditAction.FACILITY_UPDATED, ENTITY, id, "hospital=" + name);
        return HospitalDtos.Response.from(hospital);
    }

    @Transactional
    public HospitalDtos.Response updateCapacity(UUID id, HospitalDtos.CapacityRequest r) {
        Hospital hospital = findOrThrow(id);
        if (r.availableBeds() > hospital.getTotalBeds()) {
            throw new BusinessRuleException("Available beds cannot exceed total beds (" + hospital.getTotalBeds() + ")");
        }
        if (r.availableIcuBeds() > hospital.getIcuBeds()) {
            throw new BusinessRuleException("Available ICU beds cannot exceed ICU beds (" + hospital.getIcuBeds() + ")");
        }
        hospital.updateCapacity(r.availableBeds(), r.availableIcuBeds(), r.status());
        auditService.record(AuditAction.FACILITY_CAPACITY_CHANGED, ENTITY, id,
                hospital.getName() + ": beds=" + r.availableBeds() + ", icu=" + r.availableIcuBeds()
                        + ", status=" + hospital.getStatus());
        return HospitalDtos.Response.from(hospital);
    }

    @Transactional
    public void delete(UUID id) {
        Hospital hospital = findOrThrow(id);
        repository.delete(hospital);
        auditService.record(AuditAction.FACILITY_DELETED, ENTITY, id, "hospital=" + hospital.getName());
    }

    /** Ranked hospitals for a zone, using real travel times over the open road network. */
    @Transactional(readOnly = true)
    public List<HospitalDtos.Recommendation> recommend(UUID zoneId, Integer limit) {
        AffectedZone zone = zoneRepository.findById(zoneId)
                .orElseThrow(() -> new ResourceNotFoundException("Zone", zoneId));
        RoadGraph graph = networkService.loadGraph(Set.of());
        if (graph.isEmpty()) {
            throw new BusinessRuleException("The road network has no nodes. Add nodes and roads first.");
        }
        AllocationModel.ZoneInfo info = AllocationModel.ZoneInfo.from(zone, zone.getIncident().getDisasterType(), 1);
        int patients = demandEstimator.estimate(info).patients();

        RoadGraph.Node zoneNode = graph.nearestNode(zone.getLatitude(), zone.getLongitude()).orElseThrow();
        ShortestPathTree tree = router.computeFrom(graph, zoneNode.id(), RoutingProfile.AMBULANCE);

        List<HospitalRanker.Candidate> candidates = new ArrayList<>();
        Map<UUID, Double> distances = new LinkedHashMap<>();
        for (Hospital h : repository.findAll()) {
            RoadGraph.Node node = graph.nearestNode(h.getLatitude(), h.getLongitude()).orElseThrow();
            if (!tree.reachable(node.id())) {
                continue;
            }
            candidates.add(new HospitalRanker.Candidate(h.getId(), h.getName(), h.getAvailableBeds(),
                    h.getAvailableIcuBeds(), h.getSpecialization(), h.isAmbulanceAccessible(), h.getStatus(),
                    tree.minutesTo(node.id())));
            distances.put(h.getId(), tree.distanceKmTo(node.id()));
        }

        List<HospitalRanker.Ranked> ranked = ranker.rank(
                new HospitalRanker.Need(zone.getIncident().getDisasterType(), zone.getSeverity(), patients), candidates);
        int max = limit == null ? 3 : limit;
        List<HospitalDtos.Recommendation> result = new ArrayList<>();
        for (int i = 0; i < ranked.size() && i < max; i++) {
            HospitalRanker.Ranked r = ranked.get(i);
            Map<String, Double> breakdown = new LinkedHashMap<>();
            breakdown.put("capacity", r.capacityPoints());
            breakdown.put("icu", r.icuPoints());
            breakdown.put("distance", r.distancePoints());
            breakdown.put("accessibility", r.accessibilityPoints());
            breakdown.put("specialization", r.specializationPoints());
            result.add(new HospitalDtos.Recommendation(i + 1, r.candidate().id(), r.candidate().name(),
                    r.totalScore(), breakdown, round1(r.candidate().travelMinutes()),
                    round1(distances.get(r.candidate().id())), r.candidate().availableBeds(),
                    r.candidate().availableIcuBeds(), r.candidate().specialization()));
        }
        return result;
    }

    private Hospital findOrThrow(UUID id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException(ENTITY, id));
    }

    private double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
