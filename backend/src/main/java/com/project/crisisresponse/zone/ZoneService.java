package com.project.crisisresponse.zone;

import com.project.crisisresponse.audit.AuditAction;
import com.project.crisisresponse.audit.AuditService;
import com.project.crisisresponse.exception.BusinessRuleException;
import com.project.crisisresponse.exception.ConflictException;
import com.project.crisisresponse.exception.ResourceNotFoundException;
import com.project.crisisresponse.incident.Incident;
import com.project.crisisresponse.incident.IncidentEventRecorder;
import com.project.crisisresponse.incident.IncidentEventType;
import com.project.crisisresponse.incident.IncidentRepository;
import com.project.crisisresponse.incident.IncidentStatus;
import com.project.crisisresponse.zone.dto.ZoneRequest;
import com.project.crisisresponse.zone.dto.ZoneResponse;
import com.project.crisisresponse.zone.scoring.PriorityResult;
import com.project.crisisresponse.zone.scoring.PriorityScorer;
import com.project.crisisresponse.zone.scoring.ZoneScoringInput;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class ZoneService {

    private static final String ENTITY_TYPE = "AffectedZone";

    private final ZoneRepository zoneRepository;
    private final IncidentRepository incidentRepository;
    private final PriorityScorer priorityScorer;
    private final IncidentEventRecorder eventRecorder;
    private final AuditService auditService;

    public ZoneService(ZoneRepository zoneRepository,
                       IncidentRepository incidentRepository,
                       PriorityScorer priorityScorer,
                       IncidentEventRecorder eventRecorder,
                       AuditService auditService) {
        this.zoneRepository = zoneRepository;
        this.incidentRepository = incidentRepository;
        this.priorityScorer = priorityScorer;
        this.eventRecorder = eventRecorder;
        this.auditService = auditService;
    }

    @Transactional
    public ZoneResponse create(UUID incidentId, ZoneRequest request) {
        Incident incident = loadWritableIncident(incidentId);
        String name = request.name().trim();
        if (zoneRepository.existsByIncidentIdAndNameIgnoreCase(incidentId, name)) {
            throw new ConflictException("A zone named '" + name + "' already exists in this incident");
        }

        AffectedZone zone = new AffectedZone(incident);
        assessAndScore(zone, request, name);
        zone = zoneRepository.save(zone);

        eventRecorder.record(incident, IncidentEventType.ZONE_ADDED, "Zone '" + name + "' added: "
                + zone.getPriorityClass() + " priority (score " + zone.getPriorityScore() + ")");
        auditService.record(AuditAction.ZONE_CREATED, ENTITY_TYPE, zone.getId(),
                "zone=" + name + ", score=" + zone.getPriorityScore() + ", class=" + zone.getPriorityClass());
        return ZoneMapper.toResponse(zone, null);
    }

    /** Zones of an incident, ranked from highest to lowest priority (rank 1 = handle first). */
    @Transactional(readOnly = true)
    public List<ZoneResponse> listByIncident(UUID incidentId) {
        if (!incidentRepository.existsById(incidentId)) {
            throw new ResourceNotFoundException("Incident", incidentId);
        }
        List<AffectedZone> zones = zoneRepository.findByIncidentIdOrderByPriorityScoreDesc(incidentId);
        List<ZoneResponse> responses = new ArrayList<>(zones.size());
        for (int i = 0; i < zones.size(); i++) {
            responses.add(ZoneMapper.toResponse(zones.get(i), i + 1));
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public ZoneResponse get(UUID zoneId) {
        return ZoneMapper.toResponse(findOrThrow(zoneId), null);
    }

    @Transactional
    public ZoneResponse update(UUID zoneId, ZoneRequest request) {
        AffectedZone zone = findOrThrow(zoneId);
        Incident incident = loadWritableIncident(zone.getIncident().getId());
        String name = request.name().trim();
        if (zoneRepository.existsByIncidentIdAndNameIgnoreCaseAndIdNot(incident.getId(), name, zoneId)) {
            throw new ConflictException("A zone named '" + name + "' already exists in this incident");
        }

        double oldScore = zone.getPriorityScore();
        PriorityClass oldClass = zone.getPriorityClass();
        assessAndScore(zone, request, name);

        String change = "priority " + oldClass + " (" + oldScore + ") -> "
                + zone.getPriorityClass() + " (" + zone.getPriorityScore() + ")";
        eventRecorder.record(incident, IncidentEventType.ZONE_UPDATED, "Zone '" + name + "' updated: " + change);
        auditService.record(AuditAction.ZONE_UPDATED, ENTITY_TYPE, zone.getId(), "zone=" + name + ", " + change);
        return ZoneMapper.toResponse(zone, null);
    }

    @Transactional
    public void delete(UUID zoneId) {
        AffectedZone zone = findOrThrow(zoneId);
        Incident incident = loadWritableIncident(zone.getIncident().getId());
        String name = zone.getName();
        zoneRepository.delete(zone);

        eventRecorder.record(incident, IncidentEventType.ZONE_REMOVED, "Zone '" + name + "' removed");
        auditService.record(AuditAction.ZONE_DELETED, ENTITY_TYPE, zoneId, "zone=" + name);
    }

    /** Re-runs the scorer on stored data (useful after the scoring rules change). */
    @Transactional
    public ZoneResponse recalculatePriority(UUID zoneId) {
        AffectedZone zone = findOrThrow(zoneId);
        loadWritableIncident(zone.getIncident().getId());
        zone.applyScore(score(zone));
        auditService.record(AuditAction.ZONE_PRIORITY_RECALCULATED, ENTITY_TYPE, zone.getId(),
                "score=" + zone.getPriorityScore() + ", class=" + zone.getPriorityClass());
        return ZoneMapper.toResponse(zone, null);
    }

    private void assessAndScore(AffectedZone zone, ZoneRequest request, String name) {
        zone.applyAssessment(
                name,
                request.latitude(),
                request.longitude(),
                request.population(),
                request.vulnerablePopulation(),
                request.severity(),
                request.roadAccessibility(),
                request.nearbyHospitals(),
                request.nearbyShelters(),
                valueOrZero(request.medicalRequirement()),
                valueOrZero(request.rescueRequirement()),
                valueOrZero(request.foodRequirement()),
                valueOrZero(request.waterRequirement()));
        zone.applyScore(score(zone));
    }

    private PriorityResult score(AffectedZone zone) {
        return priorityScorer.score(new ZoneScoringInput(
                zone.getSeverity(),
                zone.getPopulation(),
                zone.getVulnerablePopulation(),
                zone.getRoadAccessibility(),
                zone.getNearbyHospitals(),
                zone.getNearbyShelters()));
    }

    private Incident loadWritableIncident(UUID incidentId) {
        Incident incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Incident", incidentId));
        if (incident.getStatus() == IncidentStatus.ARCHIVED) {
            throw new BusinessRuleException("Zones of an archived incident cannot be changed");
        }
        return incident;
    }

    private AffectedZone findOrThrow(UUID zoneId) {
        return zoneRepository.findById(zoneId)
                .orElseThrow(() -> new ResourceNotFoundException("Zone", zoneId));
    }

    private int valueOrZero(Integer value) {
        return value == null ? 0 : value;
    }
}
