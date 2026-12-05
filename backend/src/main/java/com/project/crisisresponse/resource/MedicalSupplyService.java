package com.project.crisisresponse.resource;

import com.project.crisisresponse.audit.AuditAction;
import com.project.crisisresponse.audit.AuditService;
import com.project.crisisresponse.common.PageResponse;
import com.project.crisisresponse.common.SpecUtils;
import com.project.crisisresponse.exception.ConflictException;
import com.project.crisisresponse.exception.ResourceNotFoundException;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class MedicalSupplyService {

    private static final String ENTITY = "MedicalSupply";

    private final MedicalSupplyRepository repository;
    private final AuditService auditService;

    public MedicalSupplyService(MedicalSupplyRepository repository, AuditService auditService) {
        this.repository = repository;
        this.auditService = auditService;
    }

    @Transactional
    public MedicalSupplyDtos.Response create(MedicalSupplyDtos.Request r) {
        String name = r.name().trim();
        String location = r.locationName().trim();
        if (repository.existsByNameAndLocationName(name, location)) {
            throw new ConflictException("'" + name + "' is already stocked at " + location);
        }
        MedicalSupply supply = repository.save(new MedicalSupply(name, r.category(), r.quantity(), r.unit().trim(),
                location, r.latitude(), r.longitude(), r.minThreshold(), r.expiryDate()));
        auditService.record(AuditAction.RESOURCE_CREATED, ENTITY, supply.getId(), name + " @ " + location);
        return MedicalSupplyDtos.Response.from(supply);
    }

    @Transactional(readOnly = true)
    public PageResponse<MedicalSupplyDtos.Response> list(SupplyCategory category, String search, Pageable pageable) {
        Specification<MedicalSupply> spec = Specification
                .where(SpecUtils.<MedicalSupply>equal("category", category))
                .and(SpecUtils.<MedicalSupply>containsIgnoreCase("name", search));
        return PageResponse.from(repository.findAll(spec, pageable).map(MedicalSupplyDtos.Response::from));
    }

    @Transactional(readOnly = true)
    public List<MedicalSupplyDtos.Response> lowStock() {
        return repository.findLowStock().stream().map(MedicalSupplyDtos.Response::from).toList();
    }

    @Transactional(readOnly = true)
    public MedicalSupplyDtos.Response get(UUID id) {
        return MedicalSupplyDtos.Response.from(findOrThrow(id));
    }

    @Transactional
    public MedicalSupplyDtos.Response update(UUID id, MedicalSupplyDtos.Request r) {
        MedicalSupply supply = findOrThrow(id);
        String name = r.name().trim();
        String location = r.locationName().trim();
        if (repository.existsByNameAndLocationNameAndIdNot(name, location, id)) {
            throw new ConflictException("'" + name + "' is already stocked at " + location);
        }
        supply.apply(name, r.category(), r.quantity(), r.unit().trim(), location,
                r.latitude(), r.longitude(), r.minThreshold(), r.expiryDate());
        auditService.record(AuditAction.RESOURCE_UPDATED, ENTITY, id, name + " @ " + location + ", qty=" + r.quantity());
        return MedicalSupplyDtos.Response.from(supply);
    }

    @Transactional
    public void delete(UUID id) {
        MedicalSupply supply = findOrThrow(id);
        repository.delete(supply);
        auditService.record(AuditAction.RESOURCE_DELETED, ENTITY, id, supply.getName());
    }

    private MedicalSupply findOrThrow(UUID id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Supply", id));
    }
}
