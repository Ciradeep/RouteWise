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
                  "routeId": "R2",
                  "status": "DELAYED",
                  "delayMinutes": 10,
                  "reason": "Signal check"
                }
                """;

        mockMvc.perform(post("/api/alerts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.routeId").value("R2"))
                .andExpect(jsonPath("$.status").value("DELAYED"))
                .andExpect(jsonPath("$.delayMinutes").value(10));

        mockMvc.perform(get("/api/alerts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].routeId").value("R2"));

        mockMvc.perform(delete("/api/alerts/R2"))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/alerts/R2"))
                .andExpect(status().isNotFound());
    }

    @Test
    void postAlertReturns400ForInvalidStatus() throws Exception {
        String body = """
                {
                  "routeId": "R2",
                  "status": "BROKEN",
                  "delayMinutes": 10,
                  "reason": "Test"
                }
                """;

        mockMvc.perform(post("/api/alerts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }
}
