package com.project.crisisresponse.route;

import com.project.crisisresponse.NetworkFixtureSupport;
import com.project.crisisresponse.user.Role;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class NetworkIntegrationTest extends NetworkFixtureSupport {

    /** N1 - N2 - N3 in a line (10 + 10 minutes) plus a slow direct road N1 - N3 (30 minutes). */
    private record Triangle(double[] base, String n1, String n2, String n3, String r12, String r23, String r13) {
    }

    private Triangle triangle() throws Exception {
        String admin = adminBearer();
        double[] base = randomBase();
        String n1 = createNode(admin, uniqueName("N1"), base[0], base[1]);
        String n2 = createNode(admin, uniqueName("N2"), base[0] + 0.1, base[1]);
        String n3 = createNode(admin, uniqueName("N3"), base[0] + 0.2, base[1]);
        String r12 = createRoad(admin, uniqueCode(), n1, n2, 10.0, 8.0, null);
        String r23 = createRoad(admin, uniqueCode(), n2, n3, 10.0, 8.0, null);
        String r13 = createRoad(admin, uniqueCode(), n1, n3, 30.0, 20.0, null);
        return new Triangle(base, n1, n2, n3, r12, r23, r13);
    }

    private Map<String, Object> routeRequest(Triangle t) {
        return Map.of("fromLatitude", t.base()[0], "fromLongitude", t.base()[1],
                "toLatitude", t.base()[0] + 0.2, "toLongitude", t.base()[1], "vehicleType", "AMBULANCE");
    }

    @Test
    void routeFollowsTheFastestRoadsAndBlockedRoadsForceADetour() throws Exception {
        Triangle t = triangle();
        String coordinator = bearerFor(Role.RESPONSE_COORDINATOR);

        mockMvc.perform(post("/api/routes/recommend").header("Authorization", coordinator)
                        .contentType(MediaType.APPLICATION_JSON).content(json(routeRequest(t))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feasible").value(true))
                .andExpect(jsonPath("$.algorithm").value("DIJKSTRA"))
                .andExpect(jsonPath("$.points", hasSize(3)))
                .andExpect(jsonPath("$.segments", hasSize(2)))
                .andExpect(jsonPath("$.totalMinutes").value(20.0))
                .andExpect(jsonPath("$.totalDistanceKm").value(16.0));

        // Block N1-N2: the slow direct road is now the only way.
        mockMvc.perform(patch("/api/network/roads/" + t.r12() + "/status").header("Authorization", coordinator)
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("status", "BLOCKED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BLOCKED"));
        mockMvc.perform(post("/api/routes/recommend").header("Authorization", coordinator)
                        .contentType(MediaType.APPLICATION_JSON).content(json(routeRequest(t))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.points", hasSize(2)))
                .andExpect(jsonPath("$.totalMinutes").value(30.0));

        // Reopen it: back to the fast route.
        mockMvc.perform(patch("/api/network/roads/" + t.r12() + "/status").header("Authorization", coordinator)
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("status", "OPEN"))))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/routes/recommend").header("Authorization", coordinator)
                        .contentType(MediaType.APPLICATION_JSON).content(json(routeRequest(t))))
                .andExpect(jsonPath("$.totalMinutes").value(20.0));
    }

    @Test
    void whenEveryRoadIsBlockedTheRouteIsReportedAsNotFeasible() throws Exception {
        Triangle t = triangle();
        String coordinator = bearerFor(Role.RESPONSE_COORDINATOR);
        for (String road : new String[]{t.r12(), t.r13()}) {
            mockMvc.perform(patch("/api/network/roads/" + road + "/status").header("Authorization", coordinator)
                            .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("status", "BLOCKED"))))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(post("/api/routes/recommend").header("Authorization", coordinator)
                        .contentType(MediaType.APPLICATION_JSON).content(json(routeRequest(t))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feasible").value(false))
                .andExpect(jsonPath("$.message", containsString("No open road")));
    }

    @Test
    void networkEditsAreAdminOnlyButCoordinatorsCanBlockRoads() throws Exception {
        Triangle t = triangle();

        mockMvc.perform(post("/api/network/nodes").header("Authorization", bearerFor(Role.RESPONSE_COORDINATOR))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", uniqueName("X"), "latitude", 10.0, "longitude", 10.0))))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/network/roads/" + t.r13() + "/status")
                        .header("Authorization", bearerFor(Role.VIEWER))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("status", "BLOCKED"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void duplicatesAndReverseConnectionsAreRejected() throws Exception {
        Triangle t = triangle();
        String admin = adminBearer();

        mockMvc.perform(post("/api/network/roads").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("code", uniqueCode(), "sourceNodeId", t.n2(), "destinationNodeId", t.n1()))))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/network/roads").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("code", uniqueCode(), "sourceNodeId", t.n1(), "destinationNodeId", t.n1()))))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void aNodeThatIsUsedByRoadsCannotBeDeleted() throws Exception {
        Triangle t = triangle();

        mockMvc.perform(delete("/api/network/nodes/" + t.n1()).header("Authorization", adminBearer()))
                .andExpect(status().isConflict());
    }

    @Test
    void distanceAndTravelTimeAreCalculatedWhenMissing() throws Exception {
        String admin = adminBearer();
        double[] base = randomBase();
        String from = createNode(admin, uniqueName("A"), base[0], base[1]);
        String to = createNode(admin, uniqueName("B"), base[0] + 0.1, base[1]);

        mockMvc.perform(post("/api/network/roads").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("code", uniqueCode(), "sourceNodeId", from, "destinationNodeId", to))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.distanceKm").isNumber())
                .andExpect(jsonPath("$.baseTravelMinutes").isNumber())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.bidirectional").value(true));
    }

    @Test
    void invalidCoordinatesAreRejected() throws Exception {
        mockMvc.perform(post("/api/network/nodes").header("Authorization", adminBearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", uniqueName("Bad"), "latitude", 123.0, "longitude", 10.0))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.latitude").exists());
    }
}
