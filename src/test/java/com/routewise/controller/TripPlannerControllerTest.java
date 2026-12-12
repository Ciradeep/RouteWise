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
    void planEndpointReturnsScheduledJourneyAndAlternatives() throws Exception {
        mockMvc.perform(get("/api/plan")
                        .param("from", "CBE_UKK")
                        .param("to", "CBE_APT")
                        .param("time", "09:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fromStopId").value("CBE_UKK"))
                .andExpect(jsonPath("$.toStopId").value("CBE_APT"))
                .andExpect(jsonPath("$.departureTime").value("09:05"))
                .andExpect(jsonPath("$.arrivalTime").value("09:35"))
                .andExpect(jsonPath("$.estimatedMinutes").value(35))
                .andExpect(jsonPath("$.waitingMinutes").value(5))
                .andExpect(jsonPath("$.legs[0].routeCode").value("90A"))
                .andExpect(jsonPath("$.alternatives.length()").value(1));
    }

    @Test
    void planEndpointReroutesWhenDirectRouteIsCancelled() throws Exception {
        alertService.reportAlert("R_90A", AlertStatus.CANCELLED, 0, "Cancelled");

        mockMvc.perform(get("/api/plan")
                        .param("from", "CBE_UKK")
                        .param("to", "CBE_APT")
                        .param("time", "09:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transfers").value(1))
                .andExpect(jsonPath("$.activeAlerts[0].routeId").value("R_90A"));
    }

    @Test
    void planEndpointReturns404WhenStopIsUnknown() throws Exception {
        mockMvc.perform(get("/api/plan").param("from", "UNKNOWN").param("to", "CBE_APT"))
                .andExpect(status().isNotFound());
    }
}
