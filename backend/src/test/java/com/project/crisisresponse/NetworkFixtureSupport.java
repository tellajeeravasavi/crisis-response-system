package com.project.crisisresponse;

import com.project.crisisresponse.user.Role;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Helpers for tests that need a road network. Every test works in its own random area of the map,
 * so networks created by different tests never interfere with each other.
 */
public abstract class NetworkFixtureSupport extends IntegrationTestBase {

    protected double[] randomBase() {
        return new double[]{ThreadLocalRandom.current().nextDouble(20, 60),
                ThreadLocalRandom.current().nextDouble(-100, 100)};
    }

    protected String uniqueCode() {
        return "T" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
    }

    protected String uniqueName(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    protected String adminBearer() {
        return bearerFor(Role.ADMIN);
    }

    protected String createNode(String bearer, String name, double lat, double lon) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/network/nodes").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", name, "latitude", lat, "longitude", lon))))
                .andExpect(status().isCreated()).andReturn();
        return body(result).get("id").asText();
    }

    protected String createRoad(String bearer, String code, String fromId, String toId,
                                Double minutes, Double km, String risk) throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("code", code);
        request.put("sourceNodeId", fromId);
        request.put("destinationNodeId", toId);
        if (minutes != null) {
            request.put("baseTravelMinutes", minutes);
        }
        if (km != null) {
            request.put("distanceKm", km);
        }
        if (risk != null) {
            request.put("riskLevel", risk);
        }
        MvcResult result = mockMvc.perform(post("/api/network/roads").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(json(request)))
                .andExpect(status().isCreated()).andReturn();
        return body(result).get("id").asText();
    }
}
