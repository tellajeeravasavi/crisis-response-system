package com.project.crisisresponse.allocation;

import com.fasterxml.jackson.databind.JsonNode;
import com.project.crisisresponse.NetworkFixtureSupport;
import com.project.crisisresponse.user.Role;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end test of the main demo flow: network + resources + incident + zone
 * -> generate plan -> explain -> approve -> cancel.
 */
class AllocationIntegrationTest extends NetworkFixtureSupport {

    private record Scenario(String incidentId, String zoneId, String zoneName,
                            String medicineId, String foodId, String waterId) {
    }

    private String create(String url, String bearer, Object body) throws Exception {
        MvcResult result = mockMvc.perform(post(url).header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(json(body)))
                .andExpect(status().isCreated()).andReturn();
        return body(result).get("id").asText();
    }

    private String createSupply(String admin, String name, String category, int quantity, String unit,
                                double lat, double lon) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("category", category);
        body.put("quantity", quantity);
        body.put("unit", unit);
        body.put("locationName", "Test store");
        body.put("latitude", lat);
        body.put("longitude", lon);
        body.put("minThreshold", 10);
        return create("/api/supplies", admin, body);
    }

    /** A star network around a hub, with an ambulance, team, supplies, hospital and shelter on the outer nodes. */
    private Scenario buildScenario(boolean withSupplies) throws Exception {
        String admin = adminBearer();
        String coordinator = bearerFor(Role.RESPONSE_COORDINATOR);
        double[] base = randomBase();
        double zoneLat = base[0], zoneLon = base[1];
        double ambLat = base[0], ambLon = base[1] + 0.2;
        double teamLat = base[0] + 0.2, teamLon = base[1];
        double hospLat = base[0] + 0.2, hospLon = base[1] + 0.2;
        double shelterLat = base[0] + 0.1, shelterLon = base[1] + 0.3;

        String hub = createNode(admin, uniqueName("Hub"), base[0] + 0.1, base[1] + 0.1);
        for (double[] point : new double[][]{{zoneLat, zoneLon}, {ambLat, ambLon}, {teamLat, teamLon},
                {hospLat, hospLon}, {shelterLat, shelterLon}}) {
            String node = createNode(admin, uniqueName("Spoke"), point[0], point[1]);
            createRoad(admin, uniqueCode(), hub, node, 10.0, 10.0, null);
        }

        Map<String, Object> ambulance = new HashMap<>();
        ambulance.put("vehicleNumber", uniqueName("amb"));
        ambulance.put("type", "ADVANCED_LIFE_SUPPORT");
        ambulance.put("capacity", 4);
        ambulance.put("latitude", ambLat);
        ambulance.put("longitude", ambLon);
        create("/api/ambulances", admin, ambulance);

        create("/api/rescue-teams", admin, Map.of("name", uniqueName("Team"), "specialization", "WATER_RESCUE",
                "members", 12, "latitude", teamLat, "longitude", teamLon));

        Map<String, Object> hospital = new HashMap<>();
        hospital.put("name", uniqueName("Hospital"));
        hospital.put("latitude", hospLat);
        hospital.put("longitude", hospLon);
        hospital.put("totalBeds", 300);
        hospital.put("availableBeds", 200);
        hospital.put("icuBeds", 30);
        hospital.put("availableIcuBeds", 20);
        hospital.put("emergencyCapacity", 40);
        hospital.put("specialization", "GENERAL");
        hospital.put("ambulanceAccessible", true);
        create("/api/hospitals", admin, hospital);

        Map<String, Object> shelter = new HashMap<>();
        shelter.put("name", uniqueName("Shelter"));
        shelter.put("latitude", shelterLat);
        shelter.put("longitude", shelterLon);
        shelter.put("totalCapacity", 1500);
        shelter.put("availableCapacity", 1000);
        shelter.put("roadAccessibility", "GOOD");
        shelter.put("facilities", new String[]{"WATER", "FOOD", "SANITATION"});
        create("/api/shelters", admin, shelter);

        String medicine = null;
        String food = null;
        String water = null;
        if (withSupplies) {
            medicine = createSupply(admin, uniqueName("Medicine"), "MEDICINE", 500, "boxes", ambLat, ambLon);
            food = createSupply(admin, uniqueName("Food"), "FOOD", 10000, "packets", ambLat, ambLon);
            water = createSupply(admin, uniqueName("Water"), "WATER", 50000, "litres", ambLat, ambLon);
        }

        Map<String, Object> incident = new HashMap<>();
        incident.put("title", "Plan test flood");
        incident.put("disasterType", "FLOOD");
        incident.put("severity", "HIGH");
        incident.put("latitude", zoneLat);
        incident.put("longitude", zoneLon);
        String incidentId = create("/api/incidents", coordinator, incident);

        String zoneName = uniqueName("Zone");
        Map<String, Object> zone = new HashMap<>();
        zone.put("name", zoneName);
        zone.put("latitude", zoneLat);
        zone.put("longitude", zoneLon);
        zone.put("population", 3200);
        zone.put("vulnerablePopulation", 540);
        zone.put("severity", "HIGH");
        zone.put("roadAccessibility", "POOR");
        zone.put("nearbyHospitals", 1);
        zone.put("nearbyShelters", 1);
        zone.put("medicalRequirement", 120);
        zone.put("rescueRequirement", 80);
        zone.put("foodRequirement", 3200);
        zone.put("waterRequirement", 9600);
        String zoneId = create("/api/incidents/" + incidentId + "/zones", coordinator, zone);

        return new Scenario(incidentId, zoneId, zoneName, medicine, food, water);
    }

    private int quantityOf(String bearer, String supplyId) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/supplies/" + supplyId).header("Authorization", bearer))
                .andExpect(status().isOk()).andReturn();
        return body(result).get("quantity").asInt();
    }

    private JsonNode ambulance(String bearer, String id) throws Exception {
        return body(mockMvc.perform(get("/api/ambulances/" + id).header("Authorization", bearer))
                .andExpect(status().isOk()).andReturn());
    }

    @Test
    void generateExplainApproveAndCancelAPlan() throws Exception {
        Scenario s = buildScenario(true);
        String coordinator = bearerFor(Role.RESPONSE_COORDINATOR);
        String viewer = bearerFor(Role.VIEWER);
        String operator = bearerFor(Role.FIELD_OPERATOR);
        String admin = adminBearer();

        // ---- generate ----
        MvcResult generated = mockMvc.perform(post("/api/allocations/generate").header("Authorization", coordinator)
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("incidentId", s.incidentId()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.summary.status").value("DRAFT"))
                .andExpect(jsonPath("$.summary.version").value(1))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].zoneName").value(s.zoneName()))
                .andExpect(jsonPath("$.items[0].rank").value(1))
                .andExpect(jsonPath("$.items[0].priorityClass").value("HIGH"))
                .andExpect(jsonPath("$.items[0].demand.ambulances").value(5))
                .andExpect(jsonPath("$.items[0].demand.rescueTeams").value(2))
                .andExpect(jsonPath("$.items[0].ambulances").isNotEmpty())
                .andExpect(jsonPath("$.items[0].supplies").isNotEmpty())
                .andExpect(jsonPath("$.items[0].hospital.name").isNotEmpty())
                .andExpect(jsonPath("$.items[0].shelter.name").isNotEmpty())
                .andExpect(jsonPath("$.items[0].estimatedResponseMinutes").isNumber())
                .andExpect(jsonPath("$.items[0].responderRoute").isNotEmpty())
                .andReturn();
        String planId = body(generated).at("/summary/id").asText();

        // A draft reserves nothing.
        assertThat(quantityOf(admin, s.medicineId())).isEqualTo(500);

        // ---- explain ----
        mockMvc.perform(get("/api/plans/" + planId + "/explanation").header("Authorization", viewer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary", containsString("no figure is estimated")))
                .andExpect(jsonPath("$.zones[0].headline", containsString(s.zoneName())))
                .andExpect(jsonPath("$.zones[0].reasons").isNotEmpty())
                .andExpect(jsonPath("$.zones[0].decisions").isNotEmpty());

        // ---- permissions ----
        mockMvc.perform(post("/api/allocations/generate").header("Authorization", viewer)
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("incidentId", s.incidentId()))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/plans/" + planId).header("Authorization", viewer)).andExpect(status().isOk());
        mockMvc.perform(post("/api/plans/" + planId + "/approve").header("Authorization", operator))
                .andExpect(status().isForbidden());

        // ---- approve: resources assigned, supplies deducted ----
        MvcResult approved = mockMvc.perform(post("/api/plans/" + planId + "/approve").header("Authorization", coordinator))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.status").value("APPROVED"))
                .andReturn();
        String ambulanceId = body(approved).at("/items/0/ambulances/0/resourceId").asText();
        JsonNode assigned = ambulance(admin, ambulanceId);
        assertThat(assigned.get("status").asText()).isEqualTo("ASSIGNED");
        assertThat(assigned.get("currentZoneId").asText()).isEqualTo(s.zoneId());
        assertThat(quantityOf(admin, s.medicineId())).isEqualTo(500 - 24); // ceil(120 patients / 5)
        assertThat(quantityOf(admin, s.foodId())).isEqualTo(10000 - 3200);
        assertThat(quantityOf(admin, s.waterId())).isEqualTo(50000 - 9600);

        // A plan can only be approved once, and only one plan per incident can be approved.
        mockMvc.perform(post("/api/plans/" + planId + "/approve").header("Authorization", coordinator))
                .andExpect(status().isUnprocessableEntity());
        MvcResult second = mockMvc.perform(post("/api/allocations/generate").header("Authorization", coordinator)
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("incidentId", s.incidentId()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.summary.version").value(2))
                .andReturn();
        String secondPlanId = body(second).at("/summary/id").asText();
        mockMvc.perform(post("/api/plans/" + secondPlanId + "/approve").header("Authorization", coordinator))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CONFLICT"));

        // ---- cancel: resources released, supplies returned ----
        mockMvc.perform(post("/api/plans/" + planId + "/cancel").header("Authorization", coordinator))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.status").value("CANCELLED"));
        assertThat(ambulance(admin, ambulanceId).get("status").asText()).isEqualTo("AVAILABLE");
        assertThat(quantityOf(admin, s.medicineId())).isEqualTo(500);
        assertThat(quantityOf(admin, s.foodId())).isEqualTo(10000);
        assertThat(quantityOf(admin, s.waterId())).isEqualTo(50000);

        // ---- history ----
        mockMvc.perform(get("/api/incidents/" + s.incidentId() + "/plans").header("Authorization", viewer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].version").value(2));
        mockMvc.perform(get("/api/allocations/" + s.incidentId()).header("Authorization", viewer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.version").value(2));
        mockMvc.perform(get("/api/incidents/" + s.incidentId() + "/timeline").header("Authorization", viewer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].eventType", org.hamcrest.Matchers.hasItems(
                        "PLAN_GENERATED", "PLAN_APPROVED", "PLAN_CANCELLED")));
    }

    @Test
    void hospitalAndShelterRecommendationsUseTravelTimesOverTheNetwork() throws Exception {
        Scenario s = buildScenario(false);
        String coordinator = bearerFor(Role.RESPONSE_COORDINATOR);

        mockMvc.perform(post("/api/hospitals/recommend").header("Authorization", coordinator)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("zoneId", s.zoneId(), "limit", 3))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].rank").value(1))
                .andExpect(jsonPath("$[0].totalScore").isNumber())
                .andExpect(jsonPath("$[0].travelMinutes").isNumber())
                .andExpect(jsonPath("$[0].scoreBreakdown.capacity").isNumber())
                .andExpect(jsonPath("$[0].scoreBreakdown.icu").isNumber());

        mockMvc.perform(post("/api/shelters/recommend").header("Authorization", coordinator)
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("zoneId", s.zoneId()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].rank").value(1))
                .andExpect(jsonPath("$[0].coveragePercent").isNumber())
                .andExpect(jsonPath("$[0].scoreBreakdown.facilities").isNumber());

        mockMvc.perform(post("/api/hospitals/recommend").header("Authorization", bearerFor(Role.VIEWER))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("zoneId", s.zoneId()))))
                .andExpect(status().isForbidden());
    }

    @Test
    void aPlanNeedsZonesAndAnActiveIncident() throws Exception {
        String coordinator = bearerFor(Role.RESPONSE_COORDINATOR);
        Map<String, Object> incident = new HashMap<>();
        incident.put("title", "Empty incident");
        incident.put("disasterType", "FIRE");
        incident.put("severity", "LOW");
        incident.put("latitude", 12.0);
        incident.put("longitude", 77.0);
        String incidentId = create("/api/incidents", coordinator, incident);

        mockMvc.perform(post("/api/allocations/generate").header("Authorization", coordinator)
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("incidentId", incidentId))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message", containsString("affected zone")));

        mockMvc.perform(delete("/api/incidents/" + incidentId).header("Authorization", coordinator))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/allocations/generate").header("Authorization", coordinator)
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("incidentId", incidentId))))
                .andExpect(status().isUnprocessableEntity());

        mockMvc.perform(post("/api/allocations/generate").header("Authorization", coordinator)
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("incidentId", UUID.randomUUID()))))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/allocations/generate").header("Authorization", coordinator)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.incidentId").exists());
    }
}
