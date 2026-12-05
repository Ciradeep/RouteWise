package com.routewise.controller;

import com.routewise.service.RoutePlannerService;
import com.routewise.service.TransitService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TripPlannerController.class)
@Import({TransitService.class, RoutePlannerService.class})
class TripPlannerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void planEndpointReturnsTransferTripJson() throws Exception {
        mockMvc.perform(get("/api/plan").param("from", "S4").param("to", "S6"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fromStopId").value("S4"))
                .andExpect(jsonPath("$.toStopId").value("S6"))
                .andExpect(jsonPath("$.totalHops").value(3))
                .andExpect(jsonPath("$.transfers").value(1))
                .andExpect(jsonPath("$.legs.length()").value(2))
                .andExpect(jsonPath("$.legs[0].routeCode").value("M1"))
                .andExpect(jsonPath("$.legs[1].routeCode").value("M2"));
    }

    @Test
    void planEndpointReturns404WhenStopIsUnknown() throws Exception {
        mockMvc.perform(get("/api/plan").param("from", "UNKNOWN").param("to", "S6"))
                .andExpect(status().isNotFound());
    }
}
