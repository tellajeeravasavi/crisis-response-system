package com.project.crisisresponse.hospital;

import com.project.crisisresponse.IntegrationTestBase;
import com.project.crisisresponse.user.Role;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class FacilityIntegrationTest extends IntegrationTestBase {

    private Map<String, Object> hospitalBody(String name) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("latitude", -33.0);
        body.put("longitude", 151.0);
        body.put("totalBeds", 100);
        body.put("availableBeds", 60);
        body.put("icuBeds", 10);
        body.put("availableIcuBeds", 4);
        body.put("emergencyCapacity", 20);
        body.put("specialization", "TRAUMA");
        body.put("ambulanceAccessible", true);
        return body;
    }

    private Map<String, Object> shelterBody(String name) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("latitude", -33.1);
        body.put("longitude", 151.1);
        body.put("totalCapacity", 500);
        body.put("availableCapacity", 300);
        body.put("roadAccessibility", "LIMITED");
        body.put("facilities", new String[]{"WATER", "FOOD"});
        return body;
    }

    private String name(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    @Test
    void hospitalLifecycleAndPermissions() throws Exception {
        String admin = bearerFor(Role.ADMIN);
        String coordinator = bearerFor(Role.RESPONSE_COORDINATOR);
        String hospitalName = name("Hospital");

        MvcResult created = mockMvc.perform(post("/api/hospitals").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content(json(hospitalBody(hospitalName))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPERATIONAL"))
                .andExpect(jsonPath("$.specialization").value("TRAUMA"))
                .andReturn();
        String id = body(created).get("id").asText();

        mockMvc.perform(post("/api/hospitals").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content(json(hospitalBody(hospitalName))))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/hospitals").header("Authorization", coordinator)
                        .contentType(MediaType.APPLICATION_JSON).content(json(hospitalBody(name("Other")))))
                .andExpect(status().isForbidden());

        // Coordinators keep free beds and operating status up to date.
        mockMvc.perform(patch("/api/hospitals/" + id + "/capacity").header("Authorization", coordinator)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("availableBeds", 20, "availableIcuBeds", 1, "status", "LIMITED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableBeds").value(20))
                .andExpect(jsonPath("$.status").value("LIMITED"));
        mockMvc.perform(patch("/api/hospitals/" + id + "/capacity").header("Authorization", coordinator)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("availableBeds", 500, "availableIcuBeds", 1))))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void hospitalValidationChecksBedCounts() throws Exception {
        Map<String, Object> body = hospitalBody(name("Bad"));
        body.put("availableBeds", 200);
        body.put("availableIcuBeds", 50);

        mockMvc.perform(post("/api/hospitals").header("Authorization", bearerFor(Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON).content(json(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.availableBedsWithinTotal").exists())
                .andExpect(jsonPath("$.details.availableIcuWithinTotal").exists());
    }

    @Test
    void shelterLifecycle() throws Exception {
        String admin = bearerFor(Role.ADMIN);
        String coordinator = bearerFor(Role.RESPONSE_COORDINATOR);

        MvcResult created = mockMvc.perform(post("/api/shelters").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content(json(shelterBody(name("Shelter")))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.facilities", hasItem("WATER")))
                .andExpect(jsonPath("$.status").value("OPERATIONAL"))
                .andReturn();
        String id = body(created).get("id").asText();

        mockMvc.perform(patch("/api/shelters/" + id + "/capacity").header("Authorization", coordinator)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("availableCapacity", 0, "status", "FULL"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FULL"));
        mockMvc.perform(patch("/api/shelters/" + id + "/capacity").header("Authorization", coordinator)
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("availableCapacity", 9999))))
                .andExpect(status().isUnprocessableEntity());

        Map<String, Object> invalid = shelterBody(name("Bad"));
        invalid.put("availableCapacity", 900);
        mockMvc.perform(post("/api/shelters").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content(json(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.availableWithinTotal").exists());
    }
}
