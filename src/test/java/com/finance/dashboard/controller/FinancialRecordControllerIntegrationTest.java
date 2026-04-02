package com.finance.dashboard.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.finance.dashboard.dto.request.FinancialRecordRequest;
import com.finance.dashboard.dto.request.LoginRequest;
import com.finance.dashboard.enums.TransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("FinancialRecord Controller Integration Tests")
class FinancialRecordControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    private String adminToken;
    private String viewerToken;
    private String analystToken;

    @BeforeEach
    void obtainTokens() throws Exception {
        adminToken  = login("admin@finance.com",   "password123");
        viewerToken = login("viewer@finance.com",  "password123");
        analystToken= login("analyst@finance.com", "password123");
    }

    // ── GET /api/records ───────────────────────────────────────────────────────

    @Test
    @DisplayName("GET /api/records — VIEWER can list records")
    void viewerCanListRecords() throws Exception {
        mockMvc.perform(get("/api/records")
                        .header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content", hasSize(greaterThan(0))));
    }

    @Test
    @DisplayName("GET /api/records — unauthenticated returns 401")
    void unauthenticatedCannotListRecords() throws Exception {
        mockMvc.perform(get("/api/records"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /api/records — filter by type=INCOME returns only income records")
    void filterByType() throws Exception {
        mockMvc.perform(get("/api/records?type=INCOME")
                        .header("Authorization", "Bearer " + analystToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[*].type", everyItem(is("INCOME"))));
    }

    // ── POST /api/records ──────────────────────────────────────────────────────

    @Test
    @DisplayName("POST /api/records — ADMIN can create a record")
    void adminCanCreateRecord() throws Exception {
        FinancialRecordRequest request = validRequest();

        mockMvc.perform(post("/api/records")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.category").value("Freelance"))
                .andExpect(jsonPath("$.data.type").value("INCOME"));
    }

    @Test
    @DisplayName("POST /api/records — VIEWER gets 403 Forbidden")
    void viewerCannotCreateRecord() throws Exception {
        mockMvc.perform(post("/api/records")
                        .header("Authorization", "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("POST /api/records — invalid body returns 400 with field errors")
    void createRecord_validationFailure() throws Exception {
        FinancialRecordRequest bad = new FinancialRecordRequest(); // empty — all fields null

        mockMvc.perform(post("/api/records")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bad)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data.amount").exists())
                .andExpect(jsonPath("$.data.type").exists());
    }

    // ── DELETE /api/records/{id} ───────────────────────────────────────────────

    @Test
    @DisplayName("DELETE /api/records/{id} — ANALYST gets 403 Forbidden")
    void analystCannotDeleteRecord() throws Exception {
        mockMvc.perform(delete("/api/records/1")
                        .header("Authorization", "Bearer " + analystToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("DELETE /api/records/{id} — 404 for non-existent record")
    void deleteNonExistentRecord() throws Exception {
        mockMvc.perform(delete("/api/records/999999")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private String login(String email, String password) throws Exception {
        LoginRequest req = new LoginRequest();
        req.setEmail(email);
        req.setPassword(password);

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();

        String body = result.getResponse().getContentAsString();
        return objectMapper.readTree(body).at("/data/token").asText();
    }

    private FinancialRecordRequest validRequest() {
        FinancialRecordRequest req = new FinancialRecordRequest();
        req.setAmount(new BigDecimal("250.00"));
        req.setType(TransactionType.INCOME);
        req.setCategory("Freelance");
        req.setDate(LocalDate.now());
        req.setNotes("Integration test record");
        return req;
    }
}
