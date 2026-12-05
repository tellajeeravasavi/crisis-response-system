package com.project.crisisresponse.simulation;

import com.project.crisisresponse.config.OpenApiConfig;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/simulations")
@Tag(name = "Simulations", description = "What-if disaster scenario simulations and before/after comparisons")
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)
public class SimulationController {

    private final SimulationService service;

    public SimulationController(SimulationService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSE_COORDINATOR')")
    @Operation(summary = "Create a what-if simulation scenario")
    public SimulationDtos.Response create(@Valid @RequestBody SimulationDtos.CreateRequest request) {
        return service.create(request);
    }

    @PostMapping("/{id}/run")
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSE_COORDINATOR')")
    @Operation(summary = "Run a what-if scenario on an in-memory clone and compute before/after diff")
    public SimulationDtos.Response run(@PathVariable UUID id) {
        return service.run(id);
    }

    @GetMapping
    @Operation(summary = "List all simulations for an incident")
    public List<SimulationDtos.Response> list(@RequestParam UUID incidentId) {
        return service.listByIncident(incidentId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get simulation details and comparison results")
    public SimulationDtos.Response get(@PathVariable UUID id) {
        return service.get(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN', 'RESPONSE_COORDINATOR')")
    @Operation(summary = "Delete a simulation scenario")
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}
