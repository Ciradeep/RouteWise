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
    void getAllStopsReturnsStopList() throws Exception {
        mockMvc.perform(get("/api/stops"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(6))
                .andExpect(jsonPath("$[0].id").value("S1"))
                .andExpect(jsonPath("$[0].name").value("Central Station"));
    }

    @Test
    void getStopByIdReturnsStopOr404() throws Exception {
        mockMvc.perform(get("/api/stops/S1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Central Station"));

        mockMvc.perform(get("/api/stops/UNKNOWN"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getRoutesForStopReturnsServingRoutesOr404() throws Exception {
        mockMvc.perform(get("/api/stops/S1/routes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].code").value("M1"))
                .andExpect(jsonPath("$[1].code").value("M2"));

        mockMvc.perform(get("/api/stops/UNKNOWN/routes"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getRoutesAndRouteByIdReturnExpectedResults() throws Exception {
        mockMvc.perform(get("/api/routes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4));

        mockMvc.perform(get("/api/routes/R3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Crosstown Shuttle"));

        mockMvc.perform(get("/api/routes/UNKNOWN"))
                .andExpect(status().isNotFound());
    }

    @Test
    void postStopAndPostRouteCreateAndValidateResources() throws Exception {
        String stopBody = """
                {
                  "id": "S7",
                  "name": "Science Museum",
                  "zone": "Zone 2",
                  "type": "BUS"
                }
                """;

        mockMvc.perform(post("/api/stops")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(stopBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("S7"))
                .andExpect(jsonPath("$.name").value("Science Museum"));

        mockMvc.perform(post("/api/stops")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(stopBody))
                .andExpect(status().isConflict());

        String routeBody = """
                {
                  "id": "R5",
                  "code": "B30",
                  "name": "Museum Loop",
                  "mode": "BUS",
                  "stopIds": ["S2", "S7"],
                  "frequencyMinutes": 15,
                  "minutesPerStop": 7
                }
                """;

        mockMvc.perform(post("/api/routes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(routeBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("R5"))
                .andExpect(jsonPath("$.stopIds[1]").value("S7"));
    }

    @Test
    void postStopRejectsBlankFieldsAndPostRouteRejectsUnknownStop() throws Exception {
        String blankStop = """
                {
                  "id": "",
                  "name": "Unnamed",
                  "zone": "Zone 1",
                  "type": "BUS"
                }
                """;

        mockMvc.perform(post("/api/stops")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(blankStop))
                .andExpect(status().isBadRequest());

        String badRoute = """
                {
                  "id": "R9",
                  "code": "X1",
                  "name": "Ghost Line",
                  "mode": "BUS",
                  "stopIds": ["S1", "S999"],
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
