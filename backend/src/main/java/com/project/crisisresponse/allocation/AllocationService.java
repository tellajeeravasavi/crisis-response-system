package com.project.crisisresponse.allocation;

import com.project.crisisresponse.allocation.engine.AllocationModel.AllocationInput;
import com.project.crisisresponse.allocation.engine.AllocationModel.AllocationResult;
import com.project.crisisresponse.allocation.engine.AllocationModel.AmbulanceInfo;
import com.project.crisisresponse.allocation.engine.AllocationModel.HospitalInfo;
import com.project.crisisresponse.allocation.engine.AllocationModel.ResourceAssignment;
import com.project.crisisresponse.allocation.engine.AllocationModel.ShelterInfo;
import com.project.crisisresponse.allocation.engine.AllocationModel.SupplyAssignment;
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
import com.project.crisisresponse.incident.IncidentEventRecorder;
import com.project.crisisresponse.incident.IncidentEventType;
import com.project.crisisresponse.incident.IncidentRepository;
import com.project.crisisresponse.incident.IncidentStatus;
import com.project.crisisresponse.incident.Severity;
import com.project.crisisresponse.resource.AmbulanceRepository;
import com.project.crisisresponse.resource.MedicalSupplyRepository;
import com.project.crisisresponse.resource.RescueTeamRepository;
import com.project.crisisresponse.resource.ResourceStatus;
import com.project.crisisresponse.responseplan.AssignmentType;
import com.project.crisisresponse.responseplan.ItemRationale;
import com.project.crisisresponse.responseplan.PlanAssignment;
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
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Loads the current situation, runs the optimizer and stores the result as a new DRAFT plan version. */
@Service
public class AllocationService {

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
    private final PlanMapper planMapper;
    private final JsonSupport json;
    private final IncidentEventRecorder eventRecorder;
    private final AuditService auditService;

    public AllocationService(IncidentRepository incidentRepository, ZoneRepository zoneRepository,
                             AmbulanceRepository ambulanceRepository, RescueTeamRepository teamRepository,
                             MedicalSupplyRepository supplyRepository, HospitalRepository hospitalRepository,
                             ShelterRepository shelterRepository, RoadNetworkService networkService,
                             AllocationOptimizer optimizer, ResponsePlanRepository planRepository,
                             PlanMapper planMapper, JsonSupport json, IncidentEventRecorder eventRecorder,
                             AuditService auditService) {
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
        this.planMapper = planMapper;
        this.json = json;
        this.eventRecorder = eventRecorder;
        this.auditService = auditService;
    }

    @Transactional
    public ResponsePlanDtos.Plan generate(UUID incidentId) {
        Incident incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Incident", incidentId));
        if (incident.getStatus() == IncidentStatus.ARCHIVED) {
            throw new BusinessRuleException("A response plan cannot be generated for an archived incident");
        }
        List<AffectedZone> zones = zoneRepository.findByIncidentIdOrderByPriorityScoreDesc(incidentId);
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
        RoadGraph graph = networkService.loadGraph(Set.of());
        if (graph.isEmpty()) {
            throw new BusinessRuleException("The road network has no nodes. Add nodes and roads first.");
        }

        AllocationResult result = optimizer.allocate(buildInput(incident, zones, graph));
        return planMapper.toPlan(persist(incident, result));
    }

    @Transactional(readOnly = true)
    public ResponsePlanDtos.Plan latest(UUID incidentId) {
        if (!incidentRepository.existsById(incidentId)) {
            throw new ResourceNotFoundException("Incident", incidentId);
        }
        ResponsePlan plan = planRepository.findTopByIncidentIdOrderByVersionDesc(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Response plan for incident", incidentId));
        return planMapper.toPlan(plan);
    }

    // ---------------- input ----------------

    private AllocationInput buildInput(Incident incident, List<AffectedZone> zones, RoadGraph graph) {
        List<ZoneInfo> zoneInfos = new ArrayList<>();
        for (int i = 0; i < zones.size(); i++) {
            zoneInfos.add(ZoneInfo.from(zones.get(i), incident.getDisasterType(), i + 1));
        }
        LocalDate today = LocalDate.now();
        return new AllocationInput(
                zoneInfos,
                ambulanceRepository.findByStatus(ResourceStatus.AVAILABLE).stream()
                        .map(a -> new AmbulanceInfo(a.getId(), a.getVehicleNumber(), a.getType(), a.getCapacity(),
                                a.getLatitude(), a.getLongitude()))
                        .toList(),
                teamRepository.findByStatus(ResourceStatus.AVAILABLE).stream()
                        .map(t -> new TeamInfo(t.getId(), t.getName(), t.getSpecialization(), t.getMembers(),
                                t.getLatitude(), t.getLongitude()))
                        .toList(),
                supplyRepository.findAll().stream()
                        .filter(s -> s.getQuantity() > 0 && !s.isExpired(today))
                        .map(s -> new SupplyInfo(s.getId(), s.getName(), s.getCategory(), s.getQuantity(),
                                s.getUnit(), s.getMinThreshold()))
                        .toList(),
                hospitalRepository.findAll().stream()
                        .map(h -> new HospitalInfo(h.getId(), h.getName(), h.getLatitude(), h.getLongitude(),
                                h.getAvailableBeds(), h.getAvailableIcuBeds(), h.getSpecialization(),
                                h.isAmbulanceAccessible(), h.getStatus()))
                        .toList(),
                shelterRepository.findAll().stream()
                        .map(s -> new ShelterInfo(s.getId(), s.getName(), s.getLatitude(), s.getLongitude(),
                                s.getAvailableCapacity(), s.getRoadAccessibility(), Set.copyOf(s.getFacilities()),
                                s.getStatus()))
                        .toList(),
                graph);
    }

    // ---------------- persistence ----------------

    private ResponsePlan persist(Incident incident, AllocationResult result) {
        UUID incidentId = incident.getId();
        int version = planRepository.findTopByIncidentIdOrderByVersionDesc(incidentId)
                .map(ResponsePlan::getVersion).orElse(0) + 1;
        for (ResponsePlan old : planRepository.findByIncidentIdAndStatus(incidentId, PlanStatus.DRAFT)) {
            old.setStatus(PlanStatus.SUPERSEDED);
        }

        AppUserPrincipal user = SecurityUtils.requireCurrentUser();
        ResponsePlan plan = new ResponsePlan(incidentId, version, AllocationOptimizer.ALGORITHM,
                user.getId(), user.getFullName());
        plan.setMetrics(result.zones().size(), result.shortfallZones(), result.averageResponseMinutes(),
                result.worstResponseMinutes(), json.write(result.warnings()));

        for (ZoneAllocation za : result.zones()) {
            ZoneInfo z = za.zone();
            ResponsePlanItem item = new ResponsePlanItem(plan, z.id(), z.name(), z.rank(), z.priorityScore(),
                    z.priorityClass(), za.demand().ambulances(), za.demand().rescueTeams(),
                    za.demand().medicalSupplyUnits());
            if (za.hospital() != null) {
                item.setHospital(za.hospital().id(), za.hospital().name(), za.hospital().score(),
                        za.hospital().coveragePercent(), za.hospital().travelMinutes());
            }
            if (za.shelter() != null) {
                item.setShelter(za.shelter().id(), za.shelter().name(), za.shelter().score(),
                        za.shelter().coveragePercent(), za.shelter().travelMinutes());
            }
            ItemRationale rationale = new ItemRationale(z.name(), z.rank(), z.priorityScore(),
                    z.priorityClass().name(), z.severity().name(), z.roadAccessibility().name(),
                    z.population(), z.vulnerablePopulation(), z.severityPoints(), z.populationPoints(),
                    z.vulnerabilityPoints(), z.accessibilityPoints(), z.facilityPoints(),
                    za.demand().patients(), za.demand().displaced(), za.demand().ambulances(),
                    za.demand().rescueTeams(), za.demand().medicalSupplyUnits(), za.notes());
            item.setDetails(za.estimatedResponseMinutes(), json.write(za.responderRoute()),
                    json.write(za.evacuationRoute()), json.write(za.warnings()), json.write(rationale));

            for (ResourceAssignment a : za.ambulances()) {
                item.addAssignment(new PlanAssignment(item, AssignmentType.AMBULANCE, a.resourceId(), a.label(),
                        a.detail(), 1, a.travelMinutes(), a.score(), a.round()));
            }
            for (ResourceAssignment a : za.teams()) {
                item.addAssignment(new PlanAssignment(item, AssignmentType.RESCUE_TEAM, a.resourceId(), a.label(),
                        a.detail(), 1, a.travelMinutes(), a.score(), a.round()));
            }
            for (SupplyAssignment s : za.supplies()) {
                item.addAssignment(new PlanAssignment(item, AssignmentType.SUPPLY, s.supplyId(), s.name(),
                        s.category().name() + "|" + s.unit(), s.quantity(), null, null, null));
            }
            plan.addItem(item);
        }

        ResponsePlan saved = planRepository.save(plan);
        String message = "Response plan v" + version + " generated for " + result.zones().size() + " zone(s)"
                + (result.averageResponseMinutes() == null ? "" : ", average response " + result.averageResponseMinutes() + " min");
        eventRecorder.record(incident, IncidentEventType.PLAN_GENERATED, message);
        auditService.record(AuditAction.PLAN_GENERATED, "ResponsePlan", saved.getId(), message);
        return saved;
    }
}
