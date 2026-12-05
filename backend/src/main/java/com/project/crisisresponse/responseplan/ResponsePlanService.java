package com.project.crisisresponse.responseplan;

import com.project.crisisresponse.audit.AuditAction;
import com.project.crisisresponse.audit.AuditService;
import com.project.crisisresponse.auth.security.AppUserPrincipal;
import com.project.crisisresponse.auth.security.SecurityUtils;
import com.project.crisisresponse.exception.BusinessRuleException;
import com.project.crisisresponse.exception.ConflictException;
import com.project.crisisresponse.exception.ResourceNotFoundException;
import com.project.crisisresponse.incident.Incident;
import com.project.crisisresponse.incident.IncidentEventRecorder;
import com.project.crisisresponse.incident.IncidentEventType;
import com.project.crisisresponse.incident.IncidentRepository;
import com.project.crisisresponse.incident.IncidentStatus;
import com.project.crisisresponse.resource.Ambulance;
import com.project.crisisresponse.resource.AmbulanceRepository;
import com.project.crisisresponse.resource.MedicalSupply;
import com.project.crisisresponse.resource.MedicalSupplyRepository;
import com.project.crisisresponse.resource.RescueTeam;
import com.project.crisisresponse.resource.RescueTeamRepository;
import com.project.crisisresponse.resource.ResourceStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ResponsePlanService {

    private static final String ENTITY = "ResponsePlan";

    private final ResponsePlanRepository planRepository;
    private final IncidentRepository incidentRepository;
    private final AmbulanceRepository ambulanceRepository;
    private final RescueTeamRepository teamRepository;
    private final MedicalSupplyRepository supplyRepository;
    private final PlanMapper planMapper;
    private final PlanExplainer explainer;
    private final IncidentEventRecorder eventRecorder;
    private final AuditService auditService;

    public ResponsePlanService(ResponsePlanRepository planRepository, IncidentRepository incidentRepository,
                               AmbulanceRepository ambulanceRepository, RescueTeamRepository teamRepository,
                               MedicalSupplyRepository supplyRepository, PlanMapper planMapper,
                               PlanExplainer explainer, IncidentEventRecorder eventRecorder,
                               AuditService auditService) {
        this.planRepository = planRepository;
        this.incidentRepository = incidentRepository;
        this.ambulanceRepository = ambulanceRepository;
        this.teamRepository = teamRepository;
        this.supplyRepository = supplyRepository;
        this.planMapper = planMapper;
        this.explainer = explainer;
        this.eventRecorder = eventRecorder;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public ResponsePlanDtos.Plan get(UUID id) {
        return planMapper.toPlan(findOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<ResponsePlanDtos.Summary> listByIncident(UUID incidentId) {
        if (!incidentRepository.existsById(incidentId)) {
            throw new ResourceNotFoundException("Incident", incidentId);
        }
        return planRepository.findByIncidentIdOrderByVersionDesc(incidentId).stream()
                .map(planMapper::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public ResponsePlanDtos.Explanation explain(UUID id) {
        return explainer.explain(findOrThrow(id));
    }

    /**
     * Applies a DRAFT plan: ambulances and teams become ASSIGNED to their zones and supplies are deducted.
     * Everything is re-checked first, because the situation may have changed since the plan was generated.
     */
    @Transactional
    public ResponsePlanDtos.Plan approve(UUID id) {
        ResponsePlan plan = findOrThrow(id);
        if (plan.getStatus() != PlanStatus.DRAFT) {
            throw new BusinessRuleException("Only a DRAFT plan can be approved (this plan is " + plan.getStatus() + ")");
        }
        Incident incident = incidentRepository.findById(plan.getIncidentId())
                .orElseThrow(() -> new ResourceNotFoundException("Incident", plan.getIncidentId()));
        if (incident.getStatus() == IncidentStatus.ARCHIVED) {
            throw new BusinessRuleException("Plans of an archived incident cannot be approved");
        }
        if (planRepository.existsByIncidentIdAndStatus(incident.getId(), PlanStatus.APPROVED)) {
            throw new ConflictException(
                    "An approved plan already exists for this incident; cancel it before approving another");
        }

        List<PlanAssignment> assignments = allAssignments(plan);
        Map<UUID, Ambulance> ambulances = byId(ambulanceRepository.findAllById(idsOf(assignments, AssignmentType.AMBULANCE)));
        Map<UUID, RescueTeam> teams = byId(teamRepository.findAllById(idsOf(assignments, AssignmentType.RESCUE_TEAM)));
        Map<UUID, MedicalSupply> supplies = byId(supplyRepository.findAllById(idsOf(assignments, AssignmentType.SUPPLY)));

        List<String> problems = new ArrayList<>();
        for (PlanAssignment a : assignments) {
            switch (a.getType()) {
                case AMBULANCE -> {
                    Ambulance ambulance = ambulances.get(a.getResourceId());
                    if (ambulance == null) {
                        problems.add("ambulance " + a.getLabel() + " no longer exists");
                    } else if (ambulance.getStatus() != ResourceStatus.AVAILABLE) {
                        problems.add("ambulance " + a.getLabel() + " is now " + ambulance.getStatus());
                    }
                }
                case RESCUE_TEAM -> {
                    RescueTeam team = teams.get(a.getResourceId());
                    if (team == null) {
                        problems.add("rescue team " + a.getLabel() + " no longer exists");
                    } else if (team.getStatus() != ResourceStatus.AVAILABLE) {
                        problems.add("rescue team " + a.getLabel() + " is now " + team.getStatus());
                    }
                }
                case SUPPLY -> {
                    MedicalSupply supply = supplies.get(a.getResourceId());
                    if (supply == null || supply.getQuantity() < a.getQuantity()) {
                        problems.add("not enough " + a.getLabel() + " in stock");
                    }
                }
            }
        }
        if (!problems.isEmpty()) {
            throw new ConflictException("The plan can no longer be applied: " + String.join("; ", problems)
                    + ". Generate a new plan.");
        }

        for (ResponsePlanItem item : plan.getItems()) {
            for (PlanAssignment a : item.getAssignments()) {
                switch (a.getType()) {
                    case AMBULANCE -> ambulances.get(a.getResourceId()).assignTo(item.getZoneId());
                    case RESCUE_TEAM -> teams.get(a.getResourceId()).assignTo(item.getZoneId());
                    case SUPPLY -> supplies.get(a.getResourceId()).adjustQuantity(-a.getQuantity());
                }
            }
        }
        AppUserPrincipal user = SecurityUtils.requireCurrentUser();
        plan.approve(user.getId(), user.getFullName());

        String message = "Response plan v" + plan.getVersion() + " approved and applied";
        eventRecorder.record(incident, IncidentEventType.PLAN_APPROVED, message);
        auditService.record(AuditAction.PLAN_APPROVED, ENTITY, plan.getId(), message);
        return planMapper.toPlan(plan);
    }

    /** Cancels a plan. For an APPROVED plan the resources are released and the supplies returned to stock. */
    @Transactional
    public ResponsePlanDtos.Plan cancel(UUID id) {
        ResponsePlan plan = findOrThrow(id);
        if (plan.getStatus() != PlanStatus.DRAFT && plan.getStatus() != PlanStatus.APPROVED) {
            throw new BusinessRuleException("Only a DRAFT or APPROVED plan can be cancelled (this plan is "
                    + plan.getStatus() + ")");
        }
        if (plan.getStatus() == PlanStatus.APPROVED) {
            List<PlanAssignment> assignments = allAssignments(plan);
            Map<UUID, Ambulance> ambulances = byId(ambulanceRepository.findAllById(idsOf(assignments, AssignmentType.AMBULANCE)));
            Map<UUID, RescueTeam> teams = byId(teamRepository.findAllById(idsOf(assignments, AssignmentType.RESCUE_TEAM)));
            Map<UUID, MedicalSupply> supplies = byId(supplyRepository.findAllById(idsOf(assignments, AssignmentType.SUPPLY)));
            for (PlanAssignment a : assignments) {
                switch (a.getType()) {
                    case AMBULANCE -> {
                        Ambulance ambulance = ambulances.get(a.getResourceId());
                        if (ambulance != null && ambulance.getStatus().isOnAssignment()) {
                            ambulance.changeStatus(ResourceStatus.AVAILABLE);
                        }
                    }
                    case RESCUE_TEAM -> {
                        RescueTeam team = teams.get(a.getResourceId());
                        if (team != null && team.getStatus().isOnAssignment()) {
                            team.changeStatus(ResourceStatus.AVAILABLE);
                        }
                    }
                    case SUPPLY -> {
                        MedicalSupply supply = supplies.get(a.getResourceId());
                        if (supply != null) {
                            supply.adjustQuantity(a.getQuantity());
                        }
                    }
                }
            }
        }
        plan.setStatus(PlanStatus.CANCELLED);

        String message = "Response plan v" + plan.getVersion() + " cancelled";
        incidentRepository.findById(plan.getIncidentId())
                .ifPresent(incident -> eventRecorder.record(incident, IncidentEventType.PLAN_CANCELLED, message));
        auditService.record(AuditAction.PLAN_CANCELLED, ENTITY, plan.getId(), message);
        return planMapper.toPlan(plan);
    }

    // ---------------- helpers ----------------

    private ResponsePlan findOrThrow(UUID id) {
        return planRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Response plan", id));
    }

    private List<PlanAssignment> allAssignments(ResponsePlan plan) {
        List<PlanAssignment> all = new ArrayList<>();
        plan.getItems().forEach(item -> all.addAll(item.getAssignments()));
        return all;
    }

    private Set<UUID> idsOf(List<PlanAssignment> assignments, AssignmentType type) {
        Set<UUID> ids = new HashSet<>();
        for (PlanAssignment a : assignments) {
            if (a.getType() == type) {
                ids.add(a.getResourceId());
            }
        }
        return ids;
    }

    private <T extends com.project.crisisresponse.common.BaseEntity> Map<UUID, T> byId(List<T> entities) {
        Map<UUID, T> map = new HashMap<>();
        entities.forEach(e -> map.put(e.getId(), e));
        return map;
    }
}
