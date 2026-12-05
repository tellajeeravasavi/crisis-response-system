package com.project.crisisresponse.resource;

import com.fasterxml.jackson.databind.JsonNode;
import com.project.crisisresponse.IntegrationTestBase;
import com.project.crisisresponse.user.Role;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ResourceIntegrationTest extends IntegrationTestBase {

    private String vehicleNumber() {
        return "t-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private Map<String, Object> ambulanceBody(String number) {
        Map<String, Object> body = new HashMap<>();
        body.put("vehicleNumber", number);
        body.put("type", "ADVANCED_LIFE_SUPPORT");
        body.put("capacity", 4);
        body.put("medicalEquipment", "Defibrillator");
        body.put("latitude", 16.99);
        body.put("longitude", 82.24);
        return body;
    }

    private String createAmbulance(String bearer, String number) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/ambulances").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(json(ambulanceBody(number))))
                .andExpect(status().isCreated()).andReturn();
        return body(result).get("id").asText();
    }

    private void setStatus(String bearer, String id, String newStatus, int expectedHttpStatus) throws Exception {
        mockMvc.perform(patch("/api/ambulances/" + id + "/status").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("status", newStatus))))
                .andExpect(status().is(expectedHttpStatus));
    }

    @Test
    void adminCreatesAmbulanceWithNormalisedNumberAndDefaultStatus() throws Exception {
        String number = vehicleNumber();

        mockMvc.perform(post("/api/ambulances").header("Authorization", bearerFor(Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON).content(json(ambulanceBody(number))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.vehicleNumber").value(number.toUpperCase()))
                .andExpect(jsonPath("$.status").value("AVAILABLE"))
                .andExpect(jsonPath("$.type").value("ADVANCED_LIFE_SUPPORT"));
    }

    @Test
    void duplicateVehicleNumberIsRejectedEvenWithDifferentCase() throws Exception {
        String bearer = bearerFor(Role.ADMIN);
        String number = vehicleNumber();
        createAmbulance(bearer, number);

        mockMvc.perform(post("/api/ambulances").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(json(ambulanceBody(number.toUpperCase()))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CONFLICT"));
    }

    @Test
    void invalidAmbulanceReturnsFieldDetails() throws Exception {
        Map<String, Object> body = ambulanceBody(vehicleNumber());
        body.put("capacity", 0);
        body.put("latitude", 120.0);

        mockMvc.perform(post("/api/ambulances").header("Authorization", bearerFor(Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON).content(json(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.details.capacity").exists())
                .andExpect(jsonPath("$.details.latitude").exists());
    }

    @Test
    void onlyAdminsMayCreateResources() throws Exception {
        for (Role role : new Role[]{Role.RESPONSE_COORDINATOR, Role.FIELD_OPERATOR, Role.VIEWER}) {
            mockMvc.perform(post("/api/ambulances").header("Authorization", bearerFor(role))
                            .contentType(MediaType.APPLICATION_JSON).content(json(ambulanceBody(vehicleNumber()))))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void listCanBeFilteredAndSearched() throws Exception {
        String bearer = bearerFor(Role.ADMIN);
        String number = vehicleNumber();
        createAmbulance(bearer, number);

        mockMvc.perform(get("/api/ambulances?search=" + number + "&status=AVAILABLE&type=ADVANCED_LIFE_SUPPORT")
                        .header("Authorization", bearerFor(Role.VIEWER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
        mockMvc.perform(get("/api/ambulances?search=" + number + "&status=OFFLINE")
                        .header("Authorization", bearerFor(Role.VIEWER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void fieldOperatorsCanOnlyReportProgressOnResourcesOnAssignment() throws Exception {
        String admin = bearerFor(Role.ADMIN);
        String coordinator = bearerFor(Role.RESPONSE_COORDINATOR);
        String operator = bearerFor(Role.FIELD_OPERATOR);
        String id = createAmbulance(admin, vehicleNumber());

        setStatus(operator, id, "BUSY", 403);          // idle resource: not theirs to change
        setStatus(coordinator, id, "ASSIGNED", 200);   // coordinator dispatches it
        setStatus(operator, id, "MAINTENANCE", 403);   // operators cannot take it out of service
        setStatus(operator, id, "IN_TRANSIT", 200);
        setStatus(operator, id, "AVAILABLE", 200);
        setStatus(bearerFor(Role.VIEWER), id, "BUSY", 403);
    }

    @Test
    void anAmbulanceOnAssignmentCannotBeDeleted() throws Exception {
        String admin = bearerFor(Role.ADMIN);
        String id = createAmbulance(admin, vehicleNumber());
        setStatus(bearerFor(Role.RESPONSE_COORDINATOR), id, "ASSIGNED", 200);

        mockMvc.perform(delete("/api/ambulances/" + id).header("Authorization", admin))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("BUSINESS_RULE_VIOLATION"));

        setStatus(bearerFor(Role.RESPONSE_COORDINATOR), id, "AVAILABLE", 200);
        mockMvc.perform(delete("/api/ambulances/" + id).header("Authorization", admin))
                .andExpect(status().isNoContent());
    }

    @Test
    void rescueTeamsCanBeCreatedAndDuplicatesAreRejected() throws Exception {
        String admin = bearerFor(Role.ADMIN);
        String name = "Team " + UUID.randomUUID().toString().substring(0, 8);
        Map<String, Object> body = Map.of("name", name, "specialization", "WATER_RESCUE", "members", 12,
                "latitude", 17.0, "longitude", 81.8);

        mockMvc.perform(post("/api/rescue-teams").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content(json(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("AVAILABLE"));
        mockMvc.perform(post("/api/rescue-teams").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content(json(body)))
                .andExpect(status().isConflict());
    }

    @Test
    void lowStockSuppliesAreListedAndNegativeQuantitiesRejected() throws Exception {
        String admin = bearerFor(Role.ADMIN);
        String name = "Kit " + UUID.randomUUID().toString().substring(0, 8);
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("category", "FIRST_AID");
        body.put("quantity", 2);
        body.put("unit", "kits");
        body.put("locationName", "Test store");
        body.put("latitude", 17.0);
        body.put("longitude", 81.8);
        body.put("minThreshold", 10);

        mockMvc.perform(post("/api/supplies").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content(json(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.lowStock").value(true));

        MvcResult lowStock = mockMvc.perform(get("/api/supplies/low-stock").header("Authorization", admin))
                .andExpect(status().isOk()).andReturn();
        boolean found = false;
        for (JsonNode supply : body(lowStock)) {
            if (name.equals(supply.path("name").asText())) {
                found = true;
            }
        }
        assertThat(found).as("new low-stock line is listed").isTrue();

        body.put("name", name + " 2");
        body.put("quantity", -1);
        mockMvc.perform(post("/api/supplies").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content(json(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.quantity").exists());
    }

    @Test
    void summaryCountsEveryStatus() throws Exception {
        mockMvc.perform(get("/api/resources/summary").header("Authorization", bearerFor(Role.VIEWER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ambulancesByStatus.AVAILABLE").isNumber())
                .andExpect(jsonPath("$.rescueTeamsByStatus.ASSIGNED").isNumber())
                .andExpect(jsonPath("$.supplyLines").isNumber());
    }
}
