package com.project.crisisresponse.responseplan;

import com.project.crisisresponse.auth.security.Authorities;
import com.project.crisisresponse.config.OpenApiConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@Tag(name = "Response plans")
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)
public class ResponsePlanController {

    private final ResponsePlanService service;

    public ResponsePlanController(ResponsePlanService service) {
        this.service = service;
    }

    @GetMapping("/api/incidents/{incidentId}/plans")
    @Operation(summary = "All plan versions of an incident (newest first)")
    public List<ResponsePlanDtos.Summary> listByIncident(@PathVariable UUID incidentId) {
        return service.listByIncident(incidentId);
    }

    @GetMapping("/api/plans/{id}")
    public ResponsePlanDtos.Plan get(@PathVariable UUID id) {
        return service.get(id);
    }

    @GetMapping("/api/plans/{id}/explanation")
    @Operation(summary = "Explain Plan: why each zone, resource, hospital and shelter was chosen")
    public ResponsePlanDtos.Explanation explain(@PathVariable UUID id) {
        return service.explain(id);
    }

    @PostMapping("/api/plans/{id}/approve")
    @PreAuthorize(Authorities.COORDINATION)
    @Operation(summary = "Apply a DRAFT plan: assign resources and deduct supplies")
    public ResponsePlanDtos.Plan approve(@PathVariable UUID id) {
        return service.approve(id);
    }

    @PostMapping("/api/plans/{id}/cancel")
    @PreAuthorize(Authorities.COORDINATION)
    @Operation(summary = "Cancel a plan; an approved plan releases its resources")
    public ResponsePlanDtos.Plan cancel(@PathVariable UUID id) {
        return service.cancel(id);
    }
}
