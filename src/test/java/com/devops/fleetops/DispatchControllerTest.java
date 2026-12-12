package com.devops.fleetops;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DispatchControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void healthReturnsUp() throws Exception {
        mockMvc.perform(get("/api/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"))
            .andExpect(jsonPath("$.service").value("fleetops-dispatch"));
    }

    @Test
    void createDispatchComputesEtaAndSlaTier() throws Exception {
        String body = """
            {
              "vehicleId": "TRK-555",
              "origin": "Tulsa, OK",
              "destination": "Austin, TX",
              "distanceKm": 720
            }
            """;

        mockMvc.perform(post("/api/dispatches")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.estimatedHours").value(10.0))
            .andExpect(jsonPath("$.slaTier").value("LONG_HAUL"))
            .andExpect(jsonPath("$.status").value("IN_TRANSIT"));
    }

    @Test
    void rejectZeroDistance() throws Exception {
        String body = """
            {
              "vehicleId": "TRK-000",
              "origin": "A",
              "destination": "B",
              "distanceKm": 0
            }
            """;

        mockMvc.perform(post("/api/dispatches")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isBadRequest());
    }
}
