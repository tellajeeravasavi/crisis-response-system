package com.project.crisisresponse.resource;

import com.project.crisisresponse.config.OpenApiConfig;
import io.swagger.v3.oas.annotations-.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/resources")
@Tag(name = "Resources")
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)
public class ResourceSummaryController {

    private final ResourceSummaryService service;

    public ResourceSummaryController(ResourceSummaryService service) {
        this.service = service;
    }

    @GetMapping("/summary")
    @Operation(summary = "Availability of ambulances, rescue teams and supplies")
    public ResourceSummaryService.Summary summary() {
        return service.summary();
    }
}
