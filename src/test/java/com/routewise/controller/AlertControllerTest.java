package com.routewise.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AlertControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createListAndDeleteAlertLifecycle() throws Exception {
        String body = """
                {
                  "routeId": "R_90A",
                  "status": "DELAYED",
                  "delayMinutes": 15,
                  "reason": "Avinashi Road traffic"
                }
                """;

        mockMvc.perform(post("/api/alerts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.routeId").value("R_90A"))
                .andExpect(jsonPath("$.status").value("DELAYED"))
                .andExpect(jsonPath("$.delayMinutes").value(15));

        mockMvc.perform(get("/api/alerts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].routeId").value("R_90A"));

        mockMvc.perform(delete("/api/alerts/R_90A"))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/alerts/R_90A"))
                .andExpect(status().isNotFound());
    }

    @Test
    void postAlertSupportsCancelledAndRejectsInvalidStatus() throws Exception {
        String cancelled = """
                {
                  "routeId": "R_70",
                  "status": "CANCELLED",
                  "delayMinutes": 0,
                  "reason": "Maintenance"
                }
                """;

        mockMvc.perform(post("/api/alerts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cancelled))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        String invalid = """
                {
                  "routeId": "R_90A",
                  "status": "BROKEN",
                  "delayMinutes": 10,
                  "reason": "Test"
                }
                """;

        mockMvc.perform(post("/api/alerts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalid))
                .andExpect(status().isBadRequest());
    }
}
