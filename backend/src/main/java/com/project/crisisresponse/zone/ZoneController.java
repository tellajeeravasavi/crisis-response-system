package com.project.crisisresponse.zone;

import com.project.crisisresponse.auth.security.Authorities;
import com.project.crisisresponse.config.OpenApiConfig;
import com.project.crisisresponse.zone.dto.ZoneRequest;
import com.project.crisisresponse.zone.dto.ZoneResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@Tag(name = "Affected zones")
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)
public class ZoneController {

    private final ZoneService zoneService;

    public ZoneController(ZoneService zoneService) {
        this.zoneService = zoneService;
    }

    @GetMapping("/api/incidents/{incidentId}/zones")
    @Operation(summary = "Zones of an incident ranked by priority (rank 1 = handle first)")
    public List<ZoneResponse> listByIncident(@PathVariable UUID incidentId) {
        return zoneService.listByIncident(incidentId);
    }

    @PostMapping("/api/incidents/{incidentId}/zones")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(Authorities.COORDINATION)
    @Operation(summary = "Assess a new affected zone; the priority score is calculated automatically")
    public ZoneResponse create(@PathVariable UUID incidentId, @Valid @RequestBody ZoneRequest request) {
        return zoneService.create(incidentId, request);
    }

    @GetMapping("/api/zones/{id}")
    public ZoneResponse get(@PathVariable UUID id) {
        return zoneService.get(id);
    }

    @PutMapping("/api/zones/{id}")
    @PreAuthorize(Authorities.COORDINATION)
    public ZoneResponse update(@PathVariable UUID id, @Valid @RequestBody ZoneRequest request) {
        return zoneService.update(id, request);
    }

    @DeleteMapping("/api/zones/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(Authorities.COORDINATION)
    public void delete(@PathVariable UUID id) {
        zoneService.delete(id);
    }

    @PostMapping("/api/zones/{id}/recalculate-priority")
    @PreAuthorize(Authorities.COORDINATION)
    @Operation(summary = "Recompute the priority score from the stored zone data")
    public ZoneResponse recalculate(@PathVariable UUID id) {
        return zoneService.recalculatePriority(id);
    }
}
