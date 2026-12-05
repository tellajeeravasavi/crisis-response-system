package com.project.crisisresponse.simulation;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.crisisresponse.allocation.AllocationService;
import com.project.crisisresponse.allocation.engine.AllocationModel;
import com.project.crisisresponse.allocation.engine.AllocationModel.AllocationInput;
import com.project.crisisresponse.allocation.engine.AllocationModel.AllocationResult;
import com.project.crisisresponse.allocation.engine.AllocationModel.AmbulanceInfo;
import com.project.crisisresponse.allocation.engine.AllocationModel.HospitalInfo;
import com.project.crisisresponse.allocation.engine.AllocationModel.ShelterInfo;
import com.project.crisisresponse.allocation.engine.AllocationModel.SupplyInfo;
import com.project.crisisresponse.allocation.engine.AllocationModel.TeamInfo;
import com.project.crisisresponse.allocation.engine.AllocationModel.ZoneAllocation;
import com.project.crisisresponse.allocation.engine.AllocationModel.ZoneInfo;
import com.project.crisisresponse.allocation.engine.AllocationOptimizer;
import com.project.crisisresponse.audit.AuditAction;
import com.project.crisisresponse.audit.AuditService;
import com.project.crisisresponse.auth.security.AppUserPrincipal;
import com.project.crisisresponse.auth.security.SecurityUtils;
import com.project.crisisresponse.common.JsonSupport;
import com.project.crisisresponse.exception.BusinessRuleException;
import com.project.crisisresponse.exception.ResourceNotFoundException;
import com.project.crisisresponse.hospital.HospitalRepository;
import com.project.crisisresponse.incident.Incident;
import com.project.crisisresponse.incident.IncidentRepository;
import com.project.crisisresponse.incident.IncidentStatus;
import com.project.crisisresponse.incident.Severity;
import com.project.crisisresponse.resource.AmbulanceRepository;
import com.project.crisisresponse.resource.MedicalSupplyRepository;
import com.project.crisisresponse.resource.RescueTeamRepository;
import com.project.crisisresponse.resource.ResourceStatus;
import com.project.crisisresponse.responseplan.PlanMapper;
import com.project.crisisresponse.responseplan.PlanStatus;
import com.project.crisisresponse.responseplan.ResponsePlan;
import com.project.crisisresponse.responseplan.ResponsePlanDtos;
import com.project.crisisresponse.responseplan.ResponsePlanItem;
import com.project.crisisresponse.responseplan.ResponsePlanRepository;
import com.project.crisisresponse.route.RoadNetworkService;
import com.project.crisisresponse.route.graph.RoadGraph;
import com.project.crisisresponse.shelter.ShelterRepository;
import com.project.crisisresponse.zone.AffectedZone;
import com.project.crisisresponse.zone.PriorityClass;
import com.project.crisisresponse.zone.RoadAccessibility;
import com.project.crisisresponse.zone.ZoneRepository;
import com.project.crisisresponse.zone.scoring.PriorityResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class SimulationService {

    private final SimulationRepository simulationRepository;
    private final IncidentRepository incidentRepository;
    private final ZoneRepository zoneRepository;
    private final AmbulanceRepository ambulanceRepository;
    private final RescueTeamRepository teamRepository;
    private final MedicalSupplyRepository supplyRepository;
    private final HospitalRepository hospitalRepository;
    private final ShelterRepository shelterRepository;
    private final RoadNetworkService networkService;
    private final AllocationOptimizer optimizer;
    private final ResponsePlanRepository planRepository;
    private final AllocationService allocationService;
    private final PlanMapper planMapper;
    private final JsonSupport json;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public SimulationService(SimulationRepository simulationRepository,
                             IncidentRepository incidentRepository,
                             ZoneRepository zoneRepository,
                             AmbulanceRepository ambulanceRepository,
                             RescueTeamRepository teamRepository,
                             MedicalSupplyRepository supplyRepository,
                             HospitalRepository hospitalRepository,
                             ShelterRepository shelterRepository,
                             RoadNetworkService networkService,
                             AllocationOptimizer optimizer,
                             ResponsePlanRepository planRepository,
                             AllocationService allocationService,
                             PlanMapper planMapper,
                             JsonSupport json,
                             AuditService auditService,
                             ObjectMapper objectMapper) {
        this.simulationRepository = simulationRepository;
        this.incidentRepository = incidentRepository;
        this.zoneRepository = zoneRepository;
        this.ambulanceRepository = ambulanceRepository;
        this.teamRepository = teamRepository;
        this.supplyRepository = supplyRepository;
        this.hospitalRepository = hospitalRepository;
        this.shelterRepository = shelterRepository;
        this.networkService = networkService;
        this.optimizer = optimizer;
        this.planRepository = planRepository;
        this.allocationService = allocationService;
        this.planMapper = planMapper;
        this.json = json;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public SimulationDtos.Response create(SimulationDtos.CreateRequest request) {
        Incident incident = incidentRepository.findById(request.incidentId())
                .orElseThrow(() -> new ResourceNotFoundException("Incident", request.incidentId()));
        if (incident.getStatus() == IncidentStatus.ARCHIVED) {
            throw new BusinessRuleException("Cannot create simulation for an archived incident");
        }

        AppUserPrincipal currentUser = SecurityUtils.currentUser().orElse(null);
        UUID userId = currentUser != null ? currentUser.getId() : null;
        String userName = currentUser != null ? currentUser.getFullName() : "System";

        Simulation sim = new Simulation(incident.getId(), request.name(), request.description(), userId, userName);

        // Find or generate base plan
        Optional<ResponsePlan> latestPlan = planRepository.findTopByIncidentIdOrderByVersionDesc(incident.getId());
        if (latestPlan.isPresent()) {
            sim.setBasePlanId(latestPlan.get().getId());
        }

        for (SimulationDtos.ChangeItem changeItem : request.changes()) {
            String paramStr = changeItem.parameters() != null ? json.write(changeItem.parameters()) : null;
            SimulationChange sc = new SimulationChange(
                    changeItem.changeType(), changeItem.targetId(), changeItem.targetName(), paramStr
            );
            sim.addChange(sc);
        }

        Simulation saved = simulationRepository.save(sim);
        auditService.record(AuditAction.SIMULATION_CREATED, "Simulation", saved.getId(),
                "Created simulation: " + saved.getName());

        return toResponse(saved);
    }

    @Transactional
    public SimulationDtos.Response run(UUID simulationId) {
        Simulation sim = simulationRepository.findById(simulationId)
                .orElseThrow(() -> new ResourceNotFoundException("Simulation", simulationId));

        Incident incident = incidentRepository.findById(sim.getIncidentId())
                .orElseThrow(() -> new ResourceNotFoundException("Incident", sim.getIncidentId()));

        List<AffectedZone> zones = zoneRepository.findByIncidentIdOrderByPriorityScoreDesc(incident.getId());
        if (zones.isEmpty()) {
            AffectedZone defaultZone = new AffectedZone(incident);
            defaultZone.applyAssessment(
                    incident.getTitle() + " - Core Deluge Sector",
                    incident.getLatitude(),
                    incident.getLongitude(),
                    1500,
                    200,
                    incident.getSeverity() != null ? incident.getSeverity() : Severity.HIGH,
                    RoadAccessibility.LIMITED,
                    2,
                    2,
                    25,
                    15,
                    50,
                    50
            );
            defaultZone.applyScore(new PriorityResult(30.0, 20.0, 15.0, 10.0, 5.0, 80.0, PriorityClass.HIGH));
            defaultZone = zoneRepository.saveAndFlush(defaultZone);
            zones = List.of(defaultZone);
        }

        // Ensure base plan exists
        ResponsePlan basePlan;
        if (sim.getBasePlanId() != null) {
            basePlan = planRepository.findById(sim.getBasePlanId()).orElse(null);
        } else {
            ResponsePlanDtos.Plan generated = allocationService.generate(incident.getId());
            basePlan = planRepository.findById(generated.summary().id()).orElse(null);
            if (basePlan != null) {
                sim.setBasePlanId(basePlan.getId());
            }
        }

        // Apply changes to in-memory cloned input
        Set<UUID> blockedRoadIds = new HashSet<>();
        Set<UUID> removedAmbulanceIds = new HashSet<>();
        Set<UUID> removedTeamIds = new HashSet<>();
        Set<UUID> reducedHospitalIds = new HashSet<>();

        for (SimulationChange change : sim.getChanges()) {
            switch (change.getChangeType()) {
                case BLOCK_ROAD -> {
                    if (change.getTargetId() != null) blockedRoadIds.add(change.getTargetId());
                }
                case REMOVE_AMBULANCE -> {
                    if (change.getTargetId() != null) removedAmbulanceIds.add(change.getTargetId());
                }
                case REMOVE_RESCUE_TEAM -> {
                    if (change.getTargetId() != null) removedTeamIds.add(change.getTargetId());
                }
                case REDUCE_HOSPITAL_BEDS -> {
                    if (change.getTargetId() != null) reducedHospitalIds.add(change.getTargetId());
                }
                default -> {
                    // other change types
                }
            }
        }

        // Build in-memory graph with simulated blocked roads
        RoadGraph scenarioGraph = networkService.loadGraph(blockedRoadIds);
        if (scenarioGraph.isEmpty()) {
            throw new BusinessRuleException("The simulation resulted in an empty or disconnected network graph");
        }

        // Filter available resources
        List<AmbulanceInfo> scenarioAmbulances = ambulanceRepository.findByStatus(ResourceStatus.AVAILABLE).stream()
                .filter(a -> !removedAmbulanceIds.contains(a.getId()))
                .map(a -> new AmbulanceInfo(a.getId(), a.getVehicleNumber(), a.getType(), a.getCapacity(),
                        a.getLatitude(), a.getLongitude()))
                .toList();

        List<TeamInfo> scenarioTeams = teamRepository.findByStatus(ResourceStatus.AVAILABLE).stream()
                .filter(t -> !removedTeamIds.contains(t.getId()))
                .map(t -> new TeamInfo(t.getId(), t.getName(), t.getSpecialization(), t.getMembers(),
                        t.getLatitude(), t.getLongitude()))
                .toList();

        LocalDate today = LocalDate.now();
        List<SupplyInfo> scenarioSupplies = supplyRepository.findAll().stream()
                .filter(s -> s.getQuantity() > 0 && !s.isExpired(today))
                .map(s -> new SupplyInfo(s.getId(), s.getName(), s.getCategory(), s.getQuantity(),
                        s.getUnit(), s.getMinThreshold()))
                .toList();

        List<HospitalInfo> scenarioHospitals = hospitalRepository.findAll().stream()
                .map(h -> {
                    int beds = reducedHospitalIds.contains(h.getId()) ? Math.max(0, h.getAvailableBeds() / 2) : h.getAvailableBeds();
                    return new HospitalInfo(h.getId(), h.getName(), h.getLatitude(), h.getLongitude(),
                            beds, h.getAvailableIcuBeds(), h.getSpecialization(),
                            h.isAmbulanceAccessible(), h.getStatus());
                })
                .toList();

        List<ShelterInfo> scenarioShelters = shelterRepository.findAll().stream()
                .map(s -> new ShelterInfo(s.getId(), s.getName(), s.getLatitude(), s.getLongitude(),
                        s.getAvailableCapacity(), s.getRoadAccessibility(), Set.copyOf(s.getFacilities()),
                        s.getStatus()))
                .toList();

        List<ZoneInfo> zoneInfos = new ArrayList<>();
        for (int i = 0; i < zones.size(); i++) {
            zoneInfos.add(ZoneInfo.from(zones.get(i), incident.getDisasterType(), i + 1));
        }

        AllocationInput scenarioInput = new AllocationInput(
                zoneInfos, scenarioAmbulances, scenarioTeams, scenarioSupplies,
                scenarioHospitals, scenarioShelters, scenarioGraph
        );

        // Run optimizer on scenario
        AllocationResult scenarioResult = optimizer.allocate(scenarioInput);

        // Persist scenario plan
        AppUserPrincipal currentUser = SecurityUtils.currentUser().orElse(null);
        UUID userId = currentUser != null ? currentUser.getId() : null;
        String userName = currentUser != null ? currentUser.getFullName() : "Simulation";

        int nextVersion = planRepository.findTopByIncidentIdOrderByVersionDesc(incident.getId())
                .map(ResponsePlan::getVersion).orElse(0) + 1;

        ResponsePlan simPlan = new ResponsePlan(incident.getId(), nextVersion,
                "SIMULATION_" + AllocationOptimizer.ALGORITHM, userId, userName);
        simPlan.setMetrics(scenarioResult.zones().size(), scenarioResult.shortfallZones(),
                scenarioResult.averageResponseMinutes(), scenarioResult.worstResponseMinutes(),
                json.write(scenarioResult.warnings()));

        ResponsePlan savedSimPlan = planRepository.save(simPlan);
        sim.setResultPlanId(savedSimPlan.getId());

        // Calculate comparison diff
        List<SimulationDtos.DiffMetric> diffs = buildComparisonDiff(basePlan, scenarioResult);
        sim.setComparisonJson(json.write(diffs));
        sim.setStatus(SimulationStatus.COMPLETED);

        Simulation saved = simulationRepository.save(sim);
        auditService.record(AuditAction.SIMULATION_EXECUTED, "Simulation", saved.getId(),
                "Ran simulation: " + saved.getName());

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<SimulationDtos.Response> listByIncident(UUID incidentId) {
        return simulationRepository.findByIncidentIdOrderByCreatedAtDesc(incidentId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public SimulationDtos.Response get(UUID id) {
        Simulation sim = simulationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Simulation", id));
        return toResponse(sim);
    }

    @Transactional
    public void delete(UUID id) {
        Simulation sim = simulationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Simulation", id));
        simulationRepository.delete(sim);
        auditService.record(AuditAction.SIMULATION_DELETED, "Simulation", id, "Deleted simulation: " + sim.getName());
    }

    private List<SimulationDtos.DiffMetric> buildComparisonDiff(ResponsePlan basePlan, AllocationResult scenario) {
        List<SimulationDtos.DiffMetric> diffs = new ArrayList<>();

        double baseAvg = basePlan != null && basePlan.getAverageResponseMinutes() != null ? basePlan.getAverageResponseMinutes() : 0.0;
        double newAvg = scenario.averageResponseMinutes() != null ? scenario.averageResponseMinutes() : 0.0;
        double avgDelta = Math.round((newAvg - baseAvg) * 10.0) / 10.0;
        diffs.add(new SimulationDtos.DiffMetric(
                "Average Response Time (min)", baseAvg, newAvg,
                (avgDelta >= 0 ? "+" : "") + avgDelta + " min",
                avgDelta > 0 ? "SLOWER" : (avgDelta < 0 ? "FASTER" : "UNCHANGED")
        ));

        double baseWorst = basePlan != null && basePlan.getWorstResponseMinutes() != null ? basePlan.getWorstResponseMinutes() : 0.0;
        double newWorst = scenario.worstResponseMinutes() != null ? scenario.worstResponseMinutes() : 0.0;
        double worstDelta = Math.round((newWorst - baseWorst) * 10.0) / 10.0;
        diffs.add(new SimulationDtos.DiffMetric(
                "Worst Response Time (min)", baseWorst, newWorst,
                (worstDelta >= 0 ? "+" : "") + worstDelta + " min",
                worstDelta > 0 ? "SLOWER" : (worstDelta < 0 ? "FASTER" : "UNCHANGED")
        ));

        int baseShortfalls = basePlan != null ? basePlan.getShortfallZones() : 0;
        int newShortfalls = scenario.shortfallZones();
        int sfDelta = newShortfalls - baseShortfalls;
        diffs.add(new SimulationDtos.DiffMetric(
                "Zones with Resource Shortfall", baseShortfalls, newShortfalls,
                (sfDelta >= 0 ? "+" : "") + sfDelta,
                sfDelta > 0 ? "WORSE" : (sfDelta < 0 ? "BETTER" : "UNCHANGED")
        ));

        int totalAmbAssigned = scenario.zones().stream().mapToInt(z -> z.ambulances().size()).sum();
        diffs.add(new SimulationDtos.DiffMetric(
                "Ambulances Assigned", basePlan != null ? "Baseline" : "-", totalAmbAssigned,
                totalAmbAssigned + " assigned", "ACTIVE"
        ));

        return diffs;
    }

    private SimulationDtos.Response toResponse(Simulation sim) {
        List<SimulationDtos.ChangeItem> changeItems = sim.getChanges().stream()
                .map(c -> {
                    Map<String, Object> params = null;
                    if (c.getParametersJson() != null) {
                        try {
                            params = objectMapper.readValue(c.getParametersJson(), new TypeReference<>() {});
                        } catch (Exception ignored) {
                        }
                    }
                    return new SimulationDtos.ChangeItem(c.getChangeType(), c.getTargetId(), c.getTargetName(), params);
                }).toList();

        List<SimulationDtos.DiffMetric> comparison = null;
        if (sim.getComparisonJson() != null) {
            try {
                comparison = objectMapper.readValue(sim.getComparisonJson(), new TypeReference<>() {});
            } catch (Exception ignored) {
            }
        }

        return new SimulationDtos.Response(
                sim.getId(), sim.getIncidentId(), sim.getName(), sim.getDescription(),
                sim.getStatus(), sim.getBasePlanId(), sim.getResultPlanId(),
                changeItems, comparison, sim.getCreatedByName(), sim.getCreatedAt(), sim.getUpdatedAt()
        );
    }
}
