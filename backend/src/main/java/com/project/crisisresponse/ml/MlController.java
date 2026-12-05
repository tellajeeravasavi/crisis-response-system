package com.project.crisisresponse.ml;

import com.project.crisisresponse.config.OpenApiConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ml")
@Tag(name = "Machine Learning", description = "Disaster risk scoring, demand forecasting, and response times")
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)
public class MlController {

    private final MlClient mlClient;

    public MlController(MlClient mlClient) {
        this.mlClient = mlClient;
    }

    @PostMapping("/risk-prediction")
    @Operation(summary = "Predict priority score and risk category for an affected zone")
    public MlDtos.RiskResponse predictRisk(@Valid @RequestBody MlDtos.RiskRequest request) {
        return mlClient.predictRisk(request);
    }

    @PostMapping("/demand-prediction")
    @Operation(summary = "Forecast required ambulances, rescue teams, and supplies for a zone")
    public MlDtos.DemandResponse predictDemand(@Valid @RequestBody MlDtos.DemandRequest request) {
        return mlClient.predictDemand(request);
    }

    @PostMapping("/response-time")
    @Operation(summary = "Estimate travel and response time based on route distance and road risk")
    public MlDtos.ResponseTimeResponse predictResponseTime(@Valid @RequestBody MlDtos.ResponseTimeRequest request) {
        return mlClient.predictResponseTime(request);
    }

    @GetMapping("/status")
    @Operation(summary = "Check connection to Python FastAPI ML service and model statuses")
    public MlDtos.StatusResponse getStatus() {
        return mlClient.getStatus();
    }
}
