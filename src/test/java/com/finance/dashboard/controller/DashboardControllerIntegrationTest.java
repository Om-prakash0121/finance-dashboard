package com.finance.dashboard.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.finance.dashboard.dto.request.LoginRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("Dashboard Controller Integration Tests")
class DashboardControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    private String adminToken;
    private String analystToken;
    private String viewerToken;

    @BeforeEach
    void obtainTokens() throws Exception {
        adminToken   = login("admin@finance.com",   "password123");
        analystToken = login("analyst@finance.com", "password123");
        viewerToken  = login("viewer@finance.com",  "password123");
    }

    @Test
    @DisplayName("GET /api/dashboard/summary — ADMIN receives full summary")
    void adminGetsSummary() throws Exception {
        mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalIncome").isNumber())
                .andExpect(jsonPath("$.data.totalExpenses").isNumber())
                .andExpect(jsonPath("$.data.netBalance").isNumber())
                .andExpect(jsonPath("$.data.recentActivity").isArray())
                .andExpect(jsonPath("$.data.monthlyTrends").isArray())
                .andExpect(jsonPath("$.data.incomeByCategory").isMap())
                .andExpect(jsonPath("$.data.expenseByCategory").isMap());
    }

    @Test
    @DisplayName("GET /api/dashboard/summary — ANALYST can also access summary")
    void analystGetsSummary() throws Exception {
        mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + analystToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.netBalance").isNumber());
    }

    @Test
    @DisplayName("GET /api/dashboard/summary — VIEWER gets 403 Forbidden")
    void viewerCannotAccessSummary() throws Exception {
        mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/dashboard/summary — unauthenticated gets 401")
    void unauthenticatedCannotAccessSummary() throws Exception {
        mockMvc.perform(get("/api/dashboard/summary"))
                .andExpect(status().isUnauthorized());
    }

    private String login(String email, String password) throws Exception {
        LoginRequest req = new LoginRequest();
        req.setEmail(email);
        req.setPassword(password);

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .at("/data/token").asText();
    }
}
