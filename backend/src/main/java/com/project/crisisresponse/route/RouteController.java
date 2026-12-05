package com.project.crisisresponse.route;

import com.project.crisisresponse.config.OpenApiConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/routes")
@Tag(name = "Routes")
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)
public class RouteController {

    private final RouteService service;

    public RouteController(RouteService service) {
        this.service = service;
    }

    @PostMapping("/recommend")
    @Operation(summary = "Fastest feasible route between two coordinates (Dijkstra, blocked roads avoided)")
    public RouteDtos.RouteResponse recommend(@Valid @RequestBody RouteDtos.RouteRequest request) {
        return service.recommend(request);
    }
}
