package com.project.crisisresponse.route;

import com.project.crisisresponse.auth.security.Authorities;
import com.project.crisisresponse.config.OpenApiConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/network")
@Tag(name = "Road network")
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)
public class NetworkController {

    private final RoadNetworkService service;

    public NetworkController(RoadNetworkService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "All nodes and roads (for drawing the map)")
    public RouteDtos.NetworkResponse network() {
        return service.network();
    }

    @PostMapping("/nodes")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(Authorities.ADMIN_ONLY)
    public RouteDtos.NodeResponse createNode(@Valid @RequestBody RouteDtos.NodeRequest request) {
        return service.createNode(request);
    }

    @PutMapping("/nodes/{id}")
    @PreAuthorize(Authorities.ADMIN_ONLY)
    public RouteDtos.NodeResponse updateNode(@PathVariable UUID id, @Valid @RequestBody RouteDtos.NodeRequest request) {
        return service.updateNode(id, request);
    }

    @DeleteMapping("/nodes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(Authorities.ADMIN_ONLY)
    public void deleteNode(@PathVariable UUID id) {
        service.deleteNode(id);
    }

    @PostMapping("/roads")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(Authorities.ADMIN_ONLY)
    public RouteDtos.RoadResponse createRoad(@Valid @RequestBody RouteDtos.RoadRequest request) {
        return service.createRoad(request);
    }

    @PutMapping("/roads/{id}")
    @PreAuthorize(Authorities.ADMIN_ONLY)
    public RouteDtos.RoadResponse updateRoad(@PathVariable UUID id, @Valid @RequestBody RouteDtos.RoadRequest request) {
        return service.updateRoad(id, request);
    }

    @DeleteMapping("/roads/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(Authorities.ADMIN_ONLY)
    public void deleteRoad(@PathVariable UUID id) {
        service.deleteRoad(id);
    }

    @PatchMapping("/roads/{id}/status")
    @PreAuthorize(Authorities.COORDINATION)
    @Operation(summary = "Block or reopen a road")
    public RouteDtos.RoadResponse changeRoadStatus(@PathVariable UUID id,
                                                   @Valid @RequestBody RouteDtos.RoadStatusRequest request) {
        return service.changeRoadStatus(id, request.status());
    }
}
