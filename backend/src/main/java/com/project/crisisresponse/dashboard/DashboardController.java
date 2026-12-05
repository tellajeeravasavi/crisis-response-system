package com.project.crisisresponse.dashboard;

import com.project.crisisresponse.config.OpenApiConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@Tag(name = "Dashboard", description = "High-level crisis metrics, aggregated charts, and map overlays")
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)
public class DashboardController {

    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping("/summary")
    @Operation(summary = "Get high-level summary statistics across all incidents and resources")
    public DashboardDtos.Summary getSummary() {
        return service.getSummary();
    }

    @GetMapping("/charts")
    @Operation(summary = "Get aggregated data for severity, zone priorities, and resource distribution charts")
    public DashboardDtos.Charts getCharts() {
        return service.getCharts();
    }

    @GetMapping("/map")
    @Operation(summary = "Get geographic overlays for incidents, zones, hospitals, shelters, and ambulances")
    public DashboardDtos.MapData getMapData() {
        return service.getMapData();
    }
}
