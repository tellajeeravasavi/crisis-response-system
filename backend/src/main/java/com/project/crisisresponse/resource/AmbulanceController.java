package com.project.crisisresponse.resource;

import com.project.crisisresponse.auth.security.Authorities;
import com.project.crisisresponse.auth.security.FieldOperations;
import com.project.crisisresponse.common.PageResponse;
import com.project.crisisresponse.common.SortValidator;
import com.project.crisisresponse.config.OpenApiConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/ambulances")
@Tag(name = "Ambulances")
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)
public class AmbulanceController {

    private static final Set<String> SORTABLE = Set.of("vehicleNumber", "type", "capacity", "status", "createdAt");

    private final AmbulanceService service;

    public AmbulanceController(AmbulanceService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<AmbulanceDtos.Response> list(
            @RequestParam(required = false) ResourceStatus status,
            @RequestParam(required = false) AmbulanceType type,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "vehicleNumber") Pageable pageable) {
        SortValidator.validate(pageable, SORTABLE);
        return service.list(status, type, search, pageable);
    }

    @GetMapping("/{id}")
    public AmbulanceDtos.Response get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(Authorities.ADMIN_ONLY)
    public AmbulanceDtos.Response create(@Valid @RequestBody AmbulanceDtos.Request request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize(Authorities.ADMIN_ONLY)
    public AmbulanceDtos.Response update(@PathVariable UUID id, @Valid @RequestBody AmbulanceDtos.Request request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(Authorities.ADMIN_ONLY)
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize(FieldOperations.COORDINATION_OR_FIELD)
    @Operation(summary = "Update status (field operators: only on-assignment resources, see ResourceStatusPolicy)")
    public AmbulanceDtos.Response changeStatus(@PathVariable UUID id,
                                               @Valid @RequestBody StatusDtos.StatusRequest request) {
        return service.changeStatus(id, request.status());
    }
}
