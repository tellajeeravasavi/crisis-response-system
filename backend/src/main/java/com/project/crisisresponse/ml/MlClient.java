package com.project.crisisresponse.ml;

import com.project.crisisresponse.allocation.engine.AllocationModel;
import com.project.crisisresponse.allocation.engine.RuleBasedDemandEstimator;
import com.project.crisisresponse.zone.PriorityClass;
import com.project.crisisresponse.zone.scoring.PriorityResult;
import com.project.crisisresponse.zone.scoring.PriorityScorer;
import com.project.crisisresponse.zone.scoring.ZoneScoringInput;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

@Service
public class MlClient {

    private static final Logger log = LoggerFactory.getLogger(MlClient.class);

    private final RestClient restClient;
    private final PriorityScorer priorityScorer;
    private final RuleBasedDemandEstimator demandEstimator;

    public MlClient(@Value("${app.ml.service-url:http://ml-service:8000}") String mlServiceUrl,
                    PriorityScorer priorityScorer,
                    RuleBasedDemandEstimator demandEstimator) {
        this.priorityScorer = priorityScorer;
        this.demandEstimator = demandEstimator;

        String normalizedUrl = mlServiceUrl != null ? mlServiceUrl.trim() : "http://ml-service:8000";
        if (!normalizedUrl.startsWith("http://") && !normalizedUrl.startsWith("https://")) {
            normalizedUrl = "http://" + normalizedUrl;
        }

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));

        this.restClient = RestClient.builder()
                .baseUrl(normalizedUrl)
                .requestFactory(factory)
                .build();
    }

    public MlDtos.RiskResponse predictRisk(MlDtos.RiskRequest request) {
        try {
            Map<String, Object> body = Map.of(
                    "disaster_type", request.disasterType().name(),
                    "severity", request.severity().name(),
                    "population", request.population(),
                    "vulnerable_ratio", request.vulnerableRatio(),
                    "road_accessibility", request.roadAccessibility().name(),
                    "distance_to_hospital", request.distanceToHospital(),
                    "available_resources", request.availableResources() != null ? request.availableResources() : 2
            );

            return restClient.post()
                    .uri("/predict/risk")
                    .body(body)
                    .retrieve()
                    .body(MlDtos.RiskResponse.class);
        } catch (Exception ex) {
            log.warn("ML Service unavailable for risk prediction ({}). Using rule-based fallback.", ex.getMessage());
            return fallbackRisk(request);
        }
    }

    public MlDtos.DemandResponse predictDemand(MlDtos.DemandRequest request) {
        try {
            Map<String, Object> body = Map.of(
                    "disaster_type", request.disasterType().name(),
                    "severity", request.severity().name(),
                    "population", request.population(),
                    "vulnerable_population", request.vulnerablePopulation(),
                    "road_accessibility", request.roadAccessibility().name(),
                    "medical_requirement", request.medicalRequirement() != null ? request.medicalRequirement() : 0,
                    "rescue_requirement", request.rescueRequirement() != null ? request.rescueRequirement() : 0
            );

            return restClient.post()
                    .uri("/predict/demand")
                    .body(body)
                    .retrieve()
                    .body(MlDtos.DemandResponse.class);
        } catch (Exception ex) {
            log.warn("ML Service unavailable for demand prediction ({}). Using rule-based fallback.", ex.getMessage());
            return fallbackDemand(request);
        }
    }

    public MlDtos.ResponseTimeResponse predictResponseTime(MlDtos.ResponseTimeRequest request) {
        try {
            Map<String, Object> body = Map.of(
                    "distance_km", request.distanceKm(),
                    "road_accessibility", request.roadAccessibility().name(),
                    "road_risk_level", request.roadRiskLevel().name(),
                    "severity", request.severity().name(),
                    "vehicle_type", request.vehicleType().name()
            );

            return restClient.post()
                    .uri("/predict/response-time")
                    .body(body)
                    .retrieve()
                    .body(MlDtos.ResponseTimeResponse.class);
        } catch (Exception ex) {
            log.warn("ML Service unavailable for response time prediction ({}). Using rule-based fallback.", ex.getMessage());
            return fallbackResponseTime(request);
        }
    }

    public MlDtos.StatusResponse getStatus() {
        try {
            return restClient.get()
                    .uri("/health")
                    .retrieve()
                    .body(MlDtos.StatusResponse.class);
        } catch (Exception ex) {
            return new MlDtos.StatusResponse("DOWN", "ml-service", false,
                    Map.of("risk_model", false, "demand_model", false, "response_time_model", false),
                    "FALLBACK_ACTIVE: " + ex.getMessage());
        }
    }

    private MlDtos.RiskResponse fallbackRisk(MlDtos.RiskRequest req) {
        int vulnerable = (int) Math.round(req.population() * req.vulnerableRatio());
        int hospitals = req.distanceToHospital() > 20 ? 0 : (req.distanceToHospital() > 8 ? 1 : 2);
        ZoneScoringInput input = new ZoneScoringInput(
                req.severity(), req.population(), vulnerable, req.roadAccessibility(), hospitals, 1
        );
        PriorityResult result = priorityScorer.score(input);
        return new MlDtos.RiskResponse(result.totalScore(), result.priorityClass(), "rule-based-fallback", true);
    }

    private MlDtos.DemandResponse fallbackDemand(MlDtos.DemandRequest req) {
        int patients = Math.max(req.medicalRequirement() != null ? req.medicalRequirement() : 0,
                Math.max((int) Math.ceil(req.vulnerablePopulation() * 0.10),
                        (int) Math.ceil(req.population() * 0.005)));
        patients = Math.max(patients, 1);
        int ambulances = Math.max(1, (int) Math.ceil(patients / 25.0));
        int rescue = req.rescueRequirement() != null && req.rescueRequirement() > 0
                ? Math.max(1, (int) Math.ceil(req.rescueRequirement() / 40.0)) : 0;
        int medicalUnits = (int) Math.ceil(patients / 5.0);

        return new MlDtos.DemandResponse(ambulances, rescue, medicalUnits, "rule-based-fallback", true);
    }

    private MlDtos.ResponseTimeResponse fallbackResponseTime(MlDtos.ResponseTimeRequest req) {
        double speedKmPerMin = 45.0 / 60.0;
        double baseMinutes = req.distanceKm() / speedKmPerMin;
        double riskMultiplier = switch (req.roadRiskLevel()) {
            case LOW -> 1.0;
            case MEDIUM -> 1.3;
            case HIGH -> 2.0;
        };
        double accessMultiplier = switch (req.roadAccessibility()) {
            case GOOD -> 1.0;
            case LIMITED -> 1.25;
            case POOR -> 1.6;
            case CUT_OFF -> 2.2;
        };
        double minutes = Math.round((baseMinutes * riskMultiplier * accessMultiplier + 5.0) * 10.0) / 10.0;
        return new MlDtos.ResponseTimeResponse(minutes, "rule-based-fallback", true);
    }
}
