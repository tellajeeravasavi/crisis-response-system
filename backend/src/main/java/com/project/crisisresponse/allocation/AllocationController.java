package com.project.crisisresponse.allocation;

import com.project.crisisresponse.auth.security.Authorities;
import com.project.crisisresponse.config.OpenApiConfig;
import com.project.crisisresponse.responseplan.ResponsePlanDtos;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/allocations")
@Tag(name = "Resource allocation")
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)
public class AllocationController {

    private final AllocationService service;

    public AllocationController(AllocationService service) {
        this.service = service;
    }

    @PostMapping("/generate")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(Authorities.COORDINATION)
    @Operation(summary = "Run the optimizer and store the result as a new DRAFT response plan")
    public ResponsePlanDtos.Plan generate(@Valid @RequestBody ResponsePlanDtos.GenerateRequest request) {
        return service.generate(request.incidentId());
    }

    @GetMapping("/{incidentId}")
    @Operation(summary = "Latest response plan of an incident")
    public ResponsePlanDtos.Plan latest(@PathVariable UUID incidentId) {
        return service.latest(incidentId);
    }
}
