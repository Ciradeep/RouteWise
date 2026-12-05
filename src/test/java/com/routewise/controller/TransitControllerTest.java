package com.routewise.controller;

import com.routewise.service.TransitService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TransitController.class)
@Import(TransitService.class)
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
                .andExpect(jsonPath("$.length()").value(3));

        mockMvc.perform(get("/api/routes/R3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Crosstown Shuttle"));

        mockMvc.perform(get("/api/routes/UNKNOWN"))
                .andExpect(status().isNotFound());
    }
}
