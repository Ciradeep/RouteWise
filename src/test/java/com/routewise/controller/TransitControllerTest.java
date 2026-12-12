package com.routewise.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TransitControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void getAllStopsAndStopByIdReturnCoimbatoreStops() throws Exception {
        mockMvc.perform(get("/api/stops"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(30));

        mockMvc.perform(get("/api/stops/CBE_GND"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Gandhipuram Town Bus Stand"))
                .andExpect(jsonPath("$.verified").value(true));

        mockMvc.perform(get("/api/stops/UNKNOWN"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getRoutesAndDeparturesReturnCoimbatoreSchedules() throws Exception {
        mockMvc.perform(get("/api/stops/CBE_APT/routes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/routes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(7));

        mockMvc.perform(get("/api/stops/CBE_APT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verified").value(false));

        mockMvc.perform(get("/api/routes/R_90A"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("90A"))
                .andExpect(jsonPath("$.routeVerified").value(false))
                .andExpect(jsonPath("$.scheduleVerified").value(false));

        mockMvc.perform(get("/api/routes/R_70"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.routeVerified").value(true))
                .andExpect(jsonPath("$.scheduleVerified").value(false));

        mockMvc.perform(get("/api/routes/R_90A/departures"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].routeId").value("R_90A"));
    }

    @Test
    void postStopRouteAndDepartureCreateResources() throws Exception {
        String stopBody = """
                {
                  "id": "CBE_RS",
                  "name": "R.S. Puram",
                  "zone": "West Central",
                  "type": "BUS_STOP"
                }
                """;

        mockMvc.perform(post("/api/stops")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(stopBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("CBE_RS"));

        String routeBody = """
                {
                  "id": "R_10B",
                  "code": "10B",
                  "name": "R.S. Puram - Gandhipuram",
                  "mode": "BUS",
                  "stopIds": ["CBE_RS", "CBE_GND"],
                  "frequencyMinutes": 20,
                  "minutesPerStop": 5
                }
                """;

        mockMvc.perform(post("/api/routes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(routeBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("R_10B"));

        String depBody = """
                {
                  "direction": "OUTBOUND",
                  "departureTime": "09:10",
                  "verified": true
                }
                """;

        mockMvc.perform(post("/api/routes/R_10B/departures")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(depBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.departureTime").value("09:10"))
                .andExpect(jsonPath("$.verified").value(true));
    }

    @Test
    void postStopRejectsBlankFieldsAndPostRouteRejectsUnknownStop() throws Exception {
        String blankStop = """
                {
                  "id": "",
                  "name": "Unnamed",
                  "zone": "Central",
                  "type": "BUS_STOP"
                }
                """;

        mockMvc.perform(post("/api/stops")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(blankStop))
                .andExpect(status().isBadRequest());

        String badRoute = """
                {
                  "id": "R_BAD",
                  "code": "X1",
                  "name": "Ghost Line",
                  "mode": "BUS",
                  "stopIds": ["CBE_GND", "CBE_999"],
                  "frequencyMinutes": 10,
                  "minutesPerStop": 5
                }
                """;

        mockMvc.perform(post("/api/routes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badRoute))
                .andExpect(status().isBadRequest());
    }
}
