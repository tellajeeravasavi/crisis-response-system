package com.project.crisisresponse.incident;

import com.project.crisisresponse.audit.AuditAction;
import com.project.crisisresponse.audit.AuditService;
import com.project.crisisresponse.auth.security.SecurityUtils;
import com.project.crisisresponse.common.PageResponse;
import com.project.crisisresponse.exception.BusinessRuleException;
import com.project.crisisresponse.exception.ResourceNotFoundException;
import com.project.crisisresponse.incident.dto.ChangeStatusRequest;
import com.project.crisisresponse.incident.dto.CreateIncidentRequest;
import com.project.crisisresponse.incident.dto.IncidentEventResponse;
import com.project.crisisresponse.incident.dto.IncidentResponse;
import com.project.crisisresponse.incident.dto.UpdateIncidentRequest;
import com.project.crisisresponse.user.User;
import com.project.crisisresponse.user.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class IncidentService {

    private static final String ENTITY_TYPE = "Incident";

    private final IncidentRepository incidentRepository;
    private final IncidentEventRepository eventRepository;
    private final IncidentEventRecorder eventRecorder;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public IncidentService(IncidentRepository incidentRepository,
                           IncidentEventRepository eventRepository,
                           IncidentEventRecorder eventRecorder,
                           UserRepository userRepository,
                           AuditService auditService) {
        this.incidentRepository = incidentRepository;
        this.eventRepository = eventRepository;
        this.eventRecorder = eventRecorder;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @Transactional
    public IncidentResponse create(CreateIncidentRequest request) {
        User creator = userRepository.getReferenceById(SecurityUtils.requireCurrentUser().getId());
        Incident incident = new Incident(
                request.title().trim(), request.description(), request.disasterType(), request.severity(),
                request.latitude(), request.longitude(), request.startedAt(), request.imageUrl(), creator);
        incident = incidentRepository.save(incident);

        eventRecorder.record(incident, IncidentEventType.CREATED,
                "Incident reported: " + incident.getDisasterType() + ", severity " + incident.getSeverity());
        auditService.record(AuditAction.INCIDENT_CREATED, ENTITY_TYPE, incident.getId(),
                "title=" + incident.getTitle());
        return IncidentMapper.toResponse(incident);
    }

    @Transactional(readOnly = true)
    public IncidentResponse get(UUID id) {
        return IncidentMapper.toResponse(findOrThrow(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<IncidentResponse> list(IncidentStatus status, DisasterType disasterType,
                                               Severity severity, String search, boolean includeArchived,
                                               Pageable pageable) {
        Specification<Incident> spec =
                IncidentSpecifications.filter(status, disasterType, severity, search, includeArchived);
        Page<Incident> page = incidentRepository.findAll(spec, pageable);
        return PageResponse.from(page.map(IncidentMapper::toResponse));
    }

    @Transactional
    public IncidentResponse update(UUID id, UpdateIncidentRequest request) {
        Incident incident = findOrThrow(id);
        assertNotArchived(incident);

        Severity oldSeverity = incident.getSeverity();
        incident.applyUpdate(request.title().trim(), request.description(), request.disasterType(),
                request.severity(), request.latitude(), request.longitude(), request.startedAt());
        if (request.imageUrl() != null) {
            incident.setImageUrl(request.imageUrl());
        }

        String message = "Incident details updated";
        if (oldSeverity != incident.getSeverity()) {
            message += "; severity " + oldSeverity + " -> " + incident.getSeverity();
        }
        eventRecorder.record(incident, IncidentEventType.UPDATED, message);
        auditService.record(AuditAction.INCIDENT_UPDATED, ENTITY_TYPE, incident.getId(), message);
        return IncidentMapper.toResponse(incident);
    }

    @Transactional
    public IncidentResponse changeStatus(UUID id, ChangeStatusRequest request) {
        Incident incident = findOrThrow(id);
        transition(incident, request.status(), request.note(), AuditAction.INCIDENT_STATUS_CHANGED);
        return IncidentMapper.toResponse(incident);
    }

    /** "Delete" is a soft delete: the incident is archived so its history is never lost. */
    @Transactional
    public void archive(UUID id) {
        Incident incident = findOrThrow(id);
        transition(incident, IncidentStatus.ARCHIVED, "Incident cancelled/archived", AuditAction.INCIDENT_ARCHIVED);
    }

    @Transactional(readOnly = true)
    public List<IncidentEventResponse> timeline(UUID id) {
        if (!incidentRepository.existsById(id)) {
            throw new ResourceNotFoundException("Incident", id);
        }
        return eventRepository.findByIncidentIdOrderByCreatedAtAsc(id).stream()
                .map(IncidentMapper::toEventResponse)
                .toList();
    }

    private void transition(Incident incident, IncidentStatus target, String note, AuditAction auditAction) {
        IncidentStatus current = incident.getStatus();
        IncidentStatusPolicy.assertTransition(current, target);
        incident.setStatus(target);

        String message = "Status changed from " + current + " to " + target;
        if (note != null && !note.isBlank()) {
            message += ": " + note.trim();
        }
        eventRecorder.record(incident, IncidentEventType.STATUS_CHANGED, message);
        auditService.record(auditAction, ENTITY_TYPE, incident.getId(), message);
    }

    private Incident findOrThrow(UUID id) {
        return incidentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Incident", id));
    }

    private void assertNotArchived(Incident incident) {
        if (incident.getStatus() == IncidentStatus.ARCHIVED) {
            throw new BusinessRuleException("Archived incidents cannot be modified");
        }
    }
}
