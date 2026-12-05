package com.project.crisisresponse.resource;

import com.project.crisisresponse.audit.AuditAction;
import com.project.crisisresponse.audit.AuditService;
import com.project.crisisresponse.auth.security.SecurityUtils;
import com.project.crisisresponse.common.PageResponse;
import com.project.crisisresponse.common.SpecUtils;
import com.project.crisisresponse.exception.BusinessRuleException;
import com.project.crisisresponse.exception.ConflictException;
import com.project.crisisresponse.exception.ResourceNotFoundException;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class RescueTeamService {

    private static final String ENTITY = "RescueTeam";

    private final RescueTeamRepository repository;
    private final AuditService auditService;

    public RescueTeamService(RescueTeamRepository repository, AuditService auditService) {
        this.repository = repository;
        this.auditService = auditService;
    }

    @Transactional
    public RescueTeamDtos.Response create(RescueTeamDtos.Request request) {
        String name = request.name().trim();
        if (repository.existsByName(name)) {
            throw new ConflictException("A rescue team named '" + name + "' already exists");
        }
        RescueTeam team = repository.save(new RescueTeam(name, request.specialization(), request.members(),
                request.latitude(), request.longitude(), request.status()));
        auditService.record(AuditAction.RESOURCE_CREATED, ENTITY, team.getId(), "team=" + name);
        return RescueTeamDtos.Response.from(team);
    }

    @Transactional(readOnly = true)
    public PageResponse<RescueTeamDtos.Response> list(ResourceStatus status, RescueSpecialization specialization,
                                                      String search, Pageable pageable) {
        Specification<RescueTeam> spec = Specification
                .where(SpecUtils.<RescueTeam>equal("status", status))
                .and(SpecUtils.<RescueTeam>equal("specialization", specialization))
                .and(SpecUtils.<RescueTeam>containsIgnoreCase("name", search));
        return PageResponse.from(repository.findAll(spec, pageable).map(RescueTeamDtos.Response::from));
    }

    @Transactional(readOnly = true)
    public RescueTeamDtos.Response get(UUID id) {
        return RescueTeamDtos.Response.from(findOrThrow(id));
    }

    @Transactional
    public RescueTeamDtos.Response update(UUID id, RescueTeamDtos.Request request) {
        RescueTeam team = findOrThrow(id);
        String name = request.name().trim();
        if (repository.existsByNameAndIdNot(name, id)) {
            throw new ConflictException("A rescue team named '" + name + "' already exists");
        }
        team.apply(name, request.specialization(), request.members(), request.latitude(),
                request.longitude(), request.status());
        auditService.record(AuditAction.RESOURCE_UPDATED, ENTITY, id, "team=" + name);
        return RescueTeamDtos.Response.from(team);
    }

    @Transactional
    public void delete(UUID id) {
        RescueTeam team = findOrThrow(id);
        if (team.getStatus().isOnAssignment()) {
            throw new BusinessRuleException("A rescue team that is on assignment cannot be deleted");
        }
        repository.delete(team);
        auditService.record(AuditAction.RESOURCE_DELETED, ENTITY, id, "team=" + team.getName());
    }

    @Transactional
    public RescueTeamDtos.Response changeStatus(UUID id, ResourceStatus target) {
        RescueTeam team = findOrThrow(id);
        ResourceStatus before = team.getStatus();
        ResourceStatusPolicy.assertAllowed(SecurityUtils.requireCurrentUser().getRoles(), before, target);
        team.changeStatus(target);
        auditService.record(AuditAction.RESOURCE_STATUS_CHANGED, ENTITY, id,
                team.getName() + ": " + before + " -> " + target);
        return RescueTeamDtos.Response.from(team);
    }

    private RescueTeam findOrThrow(UUID id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Rescue team", id));
    }
}
