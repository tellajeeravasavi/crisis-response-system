package com.project.crisisresponse.incident;

import com.project.crisisresponse.auth.security.Authorities;
import com.project.crisisresponse.common.PageResponse;
import com.project.crisisresponse.common.SortValidator;
import com.project.crisisresponse.config.OpenApiConfig;
import com.project.crisisresponse.incident.dto.ChangeStatusRequest;
import com.project.crisisresponse.incident.dto.CreateIncidentRequest;
import com.project.crisisresponse.incident.dto.IncidentEventResponse;
import com.project.crisisresponse.incident.dto.IncidentResponse;
import com.project.crisisresponse.incident.dto.UpdateIncidentRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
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

import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/incidents")
@Tag(name = "Incidents")
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)
public class IncidentController {

    private static final Set<String> SORTABLE = Set.of(
            "reportedAt", "createdAt", "updatedAt", "startedAt", "title", "severity", "status", "disasterType");

    private final IncidentService incidentService;

    public IncidentController(IncidentService incidentService) {
        this.incidentService = incidentService;
    }

    @GetMapping
    @Operation(summary = "List incidents with optional filters (archived are hidden by default)")
    public PageResponse<IncidentResponse> list(
            @RequestParam(required = false) IncidentStatus status,
            @RequestParam(required = false) DisasterType disasterType,
            @RequestParam(required = false) Severity severity,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "false") boolean includeArchived,
            @PageableDefault(size = 20, sort = "reportedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        SortValidator.validate(pageable, SORTABLE);
        return incidentService.list(status, disasterType, severity, search, includeArchived, pageable);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(Authorities.COORDINATION)
    @Operation(summary = "Report a new incident")
    public IncidentResponse create(@Valid @RequestBody CreateIncidentRequest request) {
        return incidentService.create(request);
    }

    @GetMapping("/{id}")
    public IncidentResponse get(@PathVariable UUID id) {
        return incidentService.get(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize(Authorities.COORDINATION)
    public IncidentResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateIncidentRequest request) {
        return incidentService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize(Authorities.COORDINATION)
    @Operation(summary = "Move the incident to another status (validated by the state machine)")
    public IncidentResponse changeStatus(@PathVariable UUID id, @Valid @RequestBody ChangeStatusRequest request) {
        return incidentService.changeStatus(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(Authorities.COORDINATION)
    @Operation(summary = "Cancel/archive an incident (soft delete)")
    public void archive(@PathVariable UUID id) {
        incidentService.archive(id);
    }

    @GetMapping("/{id}/timeline")
    @Operation(summary = "Chronological history of the incident")
    public List<IncidentEventResponse> timeline(@PathVariable UUID id) {
        return incidentService.timeline(id);
    }
}
