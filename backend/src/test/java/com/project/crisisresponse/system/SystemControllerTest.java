package com.project.crisisresponse.system;

import com.project.crisisresponse.system.dto.DatabaseInfo;
import com.project.crisisresponse.system.dto.SystemInfoResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SystemController.class)
// Security rules are covered by the integration tests; this slice test only checks the web layer.
@AutoConfigureMockMvc(addFilters = false)
class SystemControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SystemInfoService systemInfoService;

    @Test
    void infoReturnsApplicationAndDatabaseDetails() throws Exception {
        when(systemInfoService.getSystemInfo()).thenReturn(new SystemInfoResponse(
                "crisis-response-backend", "0.0.1-SNAPSHOT", "UP",
                Instant.parse("2026-10-05T10:00:00Z"),
                new DatabaseInfo("PostgreSQL 16.4", true, "0.7.4")));

        mockMvc.perform(get("/api/system/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.application").value("crisis-response-backend"))
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.database.pgvectorInstalled").value(true));
    }

    @Test
    void unknownRouteReturnsStructuredNotFound() throws Exception {
        mockMvc.perform(get("/api/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("NOT_FOUND"))
                .andExpect(jsonPath("$.path").value("/api/does-not-exist"))
                .andExpect(jsonPath("$.timestamp").exists());
    }
}
