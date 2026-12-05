package com.project.crisisresponse.resource;

import com.project.crisisresponse.auth.security.Authorities;
import com.project.crisisresponse.auth.security.FieldOperations;
import com.project.crisisresponse.common.PageResponse;
import com.project.crisisresponse.common.SortValidator;
import com.project.crisisresponse.config.OpenApiConfig;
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
@RequestMapping("/api/rescue-teams")
@Tag(name = "Rescue teams")
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)
public class RescueTeamController {

    private static final Set<String> SORTABLE = Set.of("name", "specialization", "members", "status", "createdAt");

    private final RescueTeamService service;

    public RescueTeamController(RescueTeamService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<RescueTeamDtos.Response> list(
            @RequestParam(required = false) ResourceStatus status,
            @RequestParam(required = false) RescueSpecialization specialization,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        SortValidator.validate(pageable, SORTABLE);
        return service.list(status, specialization, search, pageable);
    }

    @GetMapping("/{id}")
    public RescueTeamDtos.Response get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(Authorities.ADMIN_ONLY)
    public RescueTeamDtos.Response create(@Valid @RequestBody RescueTeamDtos.Request request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize(Authorities.ADMIN_ONLY)
    public RescueTeamDtos.Response update(@PathVariable UUID id, @Valid @RequestBody RescueTeamDtos.Request request) {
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
    public RescueTeamDtos.Response changeStatus(@PathVariable UUID id,
                                                @Valid @RequestBody StatusDtos.StatusRequest request) {
        return service.changeStatus(id, request.status());
    }
}
