package com.project.crisisresponse.incident;

import com.project.crisisresponse.IntegrationTestBase;
import com.project.crisisresponse.user.Role;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class IncidentIntegrationTest extends IntegrationTestBase {

    private Map<String, Object> incidentBody(String title) {
        Map<String, Object> body = new HashMap<>();
        body.put("title", title);
        body.put("description", "Simulated demo incident");
        body.put("disasterType", "FLOOD");
        body.put("severity", "HIGH");
        body.put("latitude", 16.99);
        body.put("longitude", 82.24);
        return body;
    }

    private String createIncident(String bearer, String title) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/incidents").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(json(incidentBody(title))))
                .andExpect(status().isCreated())
                .andReturn();
        return body(result).get("id").asText();
    }

    @Test
    void coordinatorCreatesIncidentWithReportedStatus() throws Exception {
        mockMvc.perform(post("/api/incidents").header("Authorization", bearerFor(Role.RESPONSE_COORDINATOR))
                        .contentType(MediaType.APPLICATION_JSON).content(json(incidentBody("Godavari flood"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("REPORTED"))
                .andExpect(jsonPath("$.severity").value("HIGH"))
                .andExpect(jsonPath("$.allowedNextStatuses", hasItem("ASSESSING")))
                .andExpect(jsonPath("$.createdBy.email").isNotEmpty());
    }

    @Test
    void viewerAndFieldOperatorCannotCreateIncidents() throws Exception {
        for (Role role : new Role[]{Role.VIEWER, Role.FIELD_OPERATOR}) {
            mockMvc.perform(post("/api/incidents").header("Authorization", bearerFor(role))
                            .contentType(MediaType.APPLICATION_JSON).content(json(incidentBody("Not allowed"))))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void unauthenticatedRequestIsRejected() throws Exception {
        mockMvc.perform(get("/api/incidents")).andExpect(status().isUnauthorized());
    }

    @Test
    void invalidInputReturnsFieldLevelDetails() throws Exception {
        Map<String, Object> body = incidentBody("");
        body.put("latitude", 123.0);
        body.remove("severity");

        mockMvc.perform(post("/api/incidents").header("Authorization", bearerFor(Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON).content(json(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.details.title").exists())
                .andExpect(jsonPath("$.details.latitude").exists())
                .andExpect(jsonPath("$.details.severity").exists());
    }

    @Test
    void malformedJsonReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/incidents").header("Authorization", bearerFor(Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON).content("{ not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("MALFORMED_REQUEST"));
    }

    @Test
    void unknownIncidentReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/incidents/" + UUID.randomUUID()).header("Authorization", bearerFor(Role.VIEWER)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));
    }

    @Test
    void invalidStatusTransitionIsRejected() throws Exception {
        String bearer = bearerFor(Role.RESPONSE_COORDINATOR);
        String id = createIncident(bearer, "Transition test");

        mockMvc.perform(patch("/api/incidents/" + id + "/status").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("status", "RESOLVED"))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("BUSINESS_RULE_VIOLATION"));
    }

    @Test
    void validTransitionsAreRecordedOnTheTimeline() throws Exception {
        String bearer = bearerFor(Role.RESPONSE_COORDINATOR);
        String id = createIncident(bearer, "Timeline test");

        mockMvc.perform(patch("/api/incidents/" + id + "/status").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "ASSESSING", "note", "Team dispatched for assessment"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSESSING"));

        mockMvc.perform(get("/api/incidents/" + id + "/timeline").header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].eventType").value("CREATED"))
                .andExpect(jsonPath("$[1].eventType").value("STATUS_CHANGED"));
    }

    @Test
    void listSupportsSearchAndFilters() throws Exception {
        String bearer = bearerFor(Role.RESPONSE_COORDINATOR);
        String marker = "marker" + UUID.randomUUID().toString().replace("-", "");
        createIncident(bearer, "Flood " + marker);

        mockMvc.perform(get("/api/incidents?search=" + marker + "&severity=HIGH&disasterType=FLOOD")
                        .header("Authorization", bearerFor(Role.VIEWER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Flood " + marker));

        mockMvc.perform(get("/api/incidents?search=" + marker + "&severity=LOW")
                        .header("Authorization", bearerFor(Role.VIEWER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void invalidFilterOrSortValuesReturnBadRequest() throws Exception {
        String bearer = bearerFor(Role.VIEWER);

        mockMvc.perform(get("/api/incidents?severity=EXTREME").header("Authorization", bearer))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));
        mockMvc.perform(get("/api/incidents?sort=doesNotExist,asc").header("Authorization", bearer))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));
    }

    @Test
    void deleteArchivesTheIncidentAndBlocksFurtherChanges() throws Exception {
        String bearer = bearerFor(Role.RESPONSE_COORDINATOR);
        String id = createIncident(bearer, "To be cancelled");

        mockMvc.perform(delete("/api/incidents/" + id).header("Authorization", bearer))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/incidents/" + id).header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ARCHIVED"));

        mockMvc.perform(put("/api/incidents/" + id).header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(json(incidentBody("Edited after archive"))))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void updateChangesFieldsAndNotesSeverityChange() throws Exception {
        String bearer = bearerFor(Role.RESPONSE_COORDINATOR);
        String id = createIncident(bearer, "Original title");
        Map<String, Object> update = incidentBody("Updated title");
        update.put("severity", "CRITICAL");

        mockMvc.perform(put("/api/incidents/" + id).header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(json(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated title"))
                .andExpect(jsonPath("$.severity").value("CRITICAL"));

        mockMvc.perform(get("/api/incidents/" + id + "/timeline").header("Authorization", bearer))
                .andExpect(jsonPath("$[1].message").value(org.hamcrest.Matchers.containsString("HIGH -> CRITICAL")));
    }
}
