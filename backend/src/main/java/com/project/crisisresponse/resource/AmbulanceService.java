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

import java.util.Locale;
import java.util.UUID;

@Service
public class AmbulanceService {

    private static final String ENTITY = "Ambulance";

    private final AmbulanceRepository repository;
    private final AuditService auditService;

    public AmbulanceService(AmbulanceRepository repository, AuditService auditService) {
        this.repository = repository;
        this.auditService = auditService;
    }

    @Transactional
    public AmbulanceDtos.Response create(AmbulanceDtos.Request request) {
        String number = normalize(request.vehicleNumber());
        if (repository.existsByVehicleNumber(number)) {
            throw new ConflictException("An ambulance with vehicle number " + number + " already exists");
        }
        Ambulance ambulance = repository.save(new Ambulance(number, request.type(), request.capacity(),
                request.medicalEquipment(), request.latitude(), request.longitude(), request.status()));
        auditService.record(AuditAction.RESOURCE_CREATED, ENTITY, ambulance.getId(), "vehicle=" + number);
        return AmbulanceDtos.Response.from(ambulance);
    }

    @Transactional(readOnly = true)
    public PageResponse<AmbulanceDtos.Response> list(ResourceStatus status, AmbulanceType type,
                                                     String search, Pageable pageable) {
        Specification<Ambulance> spec = Specification
                .where(SpecUtils.<Ambulance>equal("status", status))
                .and(SpecUtils.<Ambulance>equal("type", type))
                .and(SpecUtils.<Ambulance>containsIgnoreCase("vehicleNumber", search));
        return PageResponse.from(repository.findAll(spec, pageable).map(AmbulanceDtos.Response::from));
    }

    @Transactional(readOnly = true)
    public AmbulanceDtos.Response get(UUID id) {
        return AmbulanceDtos.Response.from(findOrThrow(id));
    }

    @Transactional
    public AmbulanceDtos.Response update(UUID id, AmbulanceDtos.Request request) {
        Ambulance ambulance = findOrThrow(id);
        String number = normalize(request.vehicleNumber());
        if (repository.existsByVehicleNumberAndIdNot(number, id)) {
            throw new ConflictException("An ambulance with vehicle number " + number + " already exists");
        }
        ambulance.apply(number, request.type(), request.capacity(), request.medicalEquipment(),
                request.latitude(), request.longitude(), request.status());
        auditService.record(AuditAction.RESOURCE_UPDATED, ENTITY, id, "vehicle=" + number);
        return AmbulanceDtos.Response.from(ambulance);
    }

    @Transactional
    public void delete(UUID id) {
        Ambulance ambulance = findOrThrow(id);
        if (ambulance.getStatus().isOnAssignment()) {
            throw new BusinessRuleException("An ambulance that is on assignment cannot be deleted");
        }
        repository.delete(ambulance);
        auditService.record(AuditAction.RESOURCE_DELETED, ENTITY, id, "vehicle=" + ambulance.getVehicleNumber());
    }

    @Transactional
    public AmbulanceDtos.Response changeStatus(UUID id, ResourceStatus target) {
        Ambulance ambulance = findOrThrow(id);
        ResourceStatus before = ambulance.getStatus();
        ResourceStatusPolicy.assertAllowed(SecurityUtils.requireCurrentUser().getRoles(), before, target);
        ambulance.changeStatus(target);
        auditService.record(AuditAction.RESOURCE_STATUS_CHANGED, ENTITY, id,
                ambulance.getVehicleNumber() + ": " + before + " -> " + target);
        return AmbulanceDtos.Response.from(ambulance);
    }

    private Ambulance findOrThrow(UUID id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException(ENTITY, id));
    }

    private String normalize(String vehicleNumber) {
        return vehicleNumber.trim().toUpperCase(Locale.ROOT);
    }
}
