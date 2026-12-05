package com.project.crisisresponse.system;

import com.project.crisisresponse.IntegrationTestBase;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SystemInfoIntegrationTest extends IntegrationTestBase {

    @Test
    void flywayEnablesPgvectorAndEndpointReportsIt() throws Exception {
        mockMvc.perform(get("/api/system/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.database.pgvectorInstalled").value(true))
                .andExpect(jsonPath("$.database.version", containsString("PostgreSQL 16")));
    }
}
