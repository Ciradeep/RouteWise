package com.routewise.controller;

import com.routewise.model.AlertStatus;
import com.routewise.service.AlertService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TripPlannerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AlertService alertService;

    @Test
    void planEndpointReturnsFastestTripJson() throws Exception {
        mockMvc.perform(get("/api/plan").param("from", "S4").param("to", "S6"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fromStopId").value("S4"))
                .andExpect(jsonPath("$.toStopId").value("S6"))
                .andExpect(jsonPath("$.estimatedMinutes").value(20))
                .andExpect(jsonPath("$.totalHops").value(3))
                .andExpect(jsonPath("$.transfers").value(1))
                .andExpect(jsonPath("$.legs.length()").value(2))
                .andExpect(jsonPath("$.legs[0].routeCode").value("M1"))
                .andExpect(jsonPath("$.legs[1].routeCode").value("M2"));
    }

    @Test
    void planEndpointReroutesWhenAlertIsActive() throws Exception {
        alertService.reportAlert("R2", AlertStatus.DELAYED, 10, "Signal failure");

        mockMvc.perform(get("/api/plan").param("from", "S4").param("to", "S6"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estimatedMinutes").value(24))
                .andExpect(jsonPath("$.transfers").value(0))
                .andExpect(jsonPath("$.legs.length()").value(1))
                .andExpect(jsonPath("$.legs[0].routeCode").value("B20"));
    }

    @Test
    void planEndpointReturns404WhenStopIsUnknown() throws Exception {
        mockMvc.perform(get("/api/plan").param("from", "UNKNOWN").param("to", "S6"))
                .andExpect(status().isNotFound());
    }
}
