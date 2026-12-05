package com.project.crisisresponse.zone;

import com.project.crisisresponse.IntegrationTestBase;
import com.project.crisisresponse.user.Role;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ZoneIntegrationTest extends IntegrationTestBase {

    private String newIncident(String bearer) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("title", "Zone test flood");
        body.put("disasterType", "FLOOD");
        body.put("severity", "HIGH");
        body.put("latitude", 16.99);
        body.put("longitude", 82.24);
        MvcResult result = mockMvc.perform(post("/api/incidents").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(json(body)))
                .andExpect(status().isCreated()).andReturn();
        return body(result).get("id").asText();
    }

    /** HIGH severity, 3,200 people (540 vulnerable), poor roads, 1 hospital, 1 shelter => HIGH priority. */
    private Map<String, Object> zoneBody(String name) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("latitude", 16.95);
        body.put("longitude", 82.20);
        body.put("population", 3200);
        body.put("vulnerablePopulation", 540);
        body.put("severity", "HIGH");
        body.put("roadAccessibility", "POOR");
        body.put("nearbyHospitals", 1);
        body.put("nearbyShelters", 1);
        body.put("medicalRequirement", 120);
        body.put("rescueRequirement", 80);
        body.put("foodRequirement", 3200);
        body.put("waterRequirement", 9600);
        return body;
    }

    private MvcResult createZone(String bearer, String incidentId, Map<String, Object> body) throws Exception {
        return mockMvc.perform(post("/api/incidents/" + incidentId + "/zones").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(json(body)))
                .andExpect(status().isCreated()).andReturn();
    }

    @Test
    void creatingAZoneCalculatesPriorityWithBreakdown() throws Exception {
        String bearer = bearerFor(Role.RESPONSE_COORDINATOR);
        String incidentId = newIncident(bearer);

        mockMvc.perform(post("/api/incidents/" + incidentId + "/zones").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(json(zoneBody("Zone A"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.priorityClass").value("HIGH"))
                .andExpect(jsonPath("$.scoreBreakdown.severityPoints").value(21.0))
                .andExpect(jsonPath("$.scoreBreakdown.accessibilityPoints").value(10.0))
                .andExpect(jsonPath("$.scoreBreakdown.facilityScarcityPoints").value(5.0))
                .andExpect(jsonPath("$.priorityScore").isNumber());
    }

    @Test
    void zonesAreRankedByPriorityHighestFirst() throws Exception {
        String bearer = bearerFor(Role.RESPONSE_COORDINATOR);
        String incidentId = newIncident(bearer);

        Map<String, Object> low = zoneBody("Quiet village");
        low.put("population", 60);
        low.put("vulnerablePopulation", 2);
        low.put("severity", "LOW");
        low.put("roadAccessibility", "GOOD");
        low.put("nearbyHospitals", 3);
        low.put("nearbyShelters", 2);
        createZone(bearer, incidentId, low);

        Map<String, Object> critical = zoneBody("Island settlement");
        critical.put("population", 8000);
        critical.put("vulnerablePopulation", 1600);
        critical.put("severity", "CRITICAL");
        critical.put("roadAccessibility", "CUT_OFF");
        critical.put("nearbyHospitals", 0);
        critical.put("nearbyShelters", 0);
        createZone(bearer, incidentId, critical);

        mockMvc.perform(get("/api/incidents/" + incidentId + "/zones").header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").value("Island settlement"))
                .andExpect(jsonPath("$[0].rank").value(1))
                .andExpect(jsonPath("$[0].priorityClass").value("CRITICAL"))
                .andExpect(jsonPath("$[1].name").value("Quiet village"))
                .andExpect(jsonPath("$[1].rank").value(2))
                .andExpect(jsonPath("$[1].priorityClass").value("LOW"));
    }

    @Test
    void populationMustBePositiveAndVulnerableCannotExceedPopulation() throws Exception {
        String bearer = bearerFor(Role.RESPONSE_COORDINATOR);
        String incidentId = newIncident(bearer);

        Map<String, Object> zeroPopulation = zoneBody("Zero");
        zeroPopulation.put("population", 0);
        mockMvc.perform(post("/api/incidents/" + incidentId + "/zones").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(json(zeroPopulation)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.population").value("Population must be greater than 0"));

        Map<String, Object> tooManyVulnerable = zoneBody("Too many");
        tooManyVulnerable.put("population", 100);
        tooManyVulnerable.put("vulnerablePopulation", 150);
        mockMvc.perform(post("/api/incidents/" + incidentId + "/zones").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(json(tooManyVulnerable)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.vulnerableWithinPopulation").exists());
    }

    @Test
    void duplicateZoneNameInSameIncidentReturnsConflict() throws Exception {
        String bearer = bearerFor(Role.RESPONSE_COORDINATOR);
        String incidentId = newIncident(bearer);
        createZone(bearer, incidentId, zoneBody("Zone A"));

        mockMvc.perform(post("/api/incidents/" + incidentId + "/zones").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(json(zoneBody("zone a"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CONFLICT"));
    }

    @Test
    void updatingAZoneRecalculatesItsPriority() throws Exception {
        String bearer = bearerFor(Role.RESPONSE_COORDINATOR);
        String incidentId = newIncident(bearer);
        MvcResult created = createZone(bearer, incidentId, zoneBody("Zone A"));
        String zoneId = body(created).get("id").asText();
        double before = body(created).get("priorityScore").asDouble();

        Map<String, Object> worse = zoneBody("Zone A");
        worse.put("roadAccessibility", "CUT_OFF");
        worse.put("nearbyHospitals", 0);
        MvcResult updated = mockMvc.perform(put("/api/zones/" + zoneId).header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(json(worse)))
                .andExpect(status().isOk()).andReturn();

        assertThat(body(updated).get("priorityScore").asDouble()).isGreaterThan(before);
    }

    @Test
    void recalculateKeepsTheSameScoreWhenDataIsUnchanged() throws Exception {
        String bearer = bearerFor(Role.RESPONSE_COORDINATOR);
        String incidentId = newIncident(bearer);
        MvcResult created = createZone(bearer, incidentId, zoneBody("Zone A"));
        String zoneId = body(created).get("id").asText();

        mockMvc.perform(post("/api/zones/" + zoneId + "/recalculate-priority").header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.priorityScore").value(body(created).get("priorityScore").asDouble()));
    }

    @Test
    void viewerCanReadButNotModifyZones() throws Exception {
        String coordinatorBearer = bearerFor(Role.RESPONSE_COORDINATOR);
        String viewerBearer = bearerFor(Role.VIEWER);
        String incidentId = newIncident(coordinatorBearer);
        createZone(coordinatorBearer, incidentId, zoneBody("Zone A"));

        mockMvc.perform(get("/api/incidents/" + incidentId + "/zones").header("Authorization", viewerBearer))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/incidents/" + incidentId + "/zones").header("Authorization", viewerBearer)
                        .contentType(MediaType.APPLICATION_JSON).content(json(zoneBody("Zone B"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void zonesCannotBeAddedToAnArchivedIncident() throws Exception {
        String bearer = bearerFor(Role.RESPONSE_COORDINATOR);
        String incidentId = newIncident(bearer);
        mockMvc.perform(delete("/api/incidents/" + incidentId).header("Authorization", bearer))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/incidents/" + incidentId + "/zones").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(json(zoneBody("Late zone"))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("BUSINESS_RULE_VIOLATION"));
    }

    @Test
    void deletingAZoneRemovesIt() throws Exception {
        String bearer = bearerFor(Role.RESPONSE_COORDINATOR);
        String incidentId = newIncident(bearer);
        String zoneId = body(createZone(bearer, incidentId, zoneBody("Zone A"))).get("id").asText();

        mockMvc.perform(delete("/api/zones/" + zoneId).header("Authorization", bearer))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/zones/" + zoneId).header("Authorization", bearer))
                .andExpect(status().isNotFound());
    }
}
