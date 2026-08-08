package com.p2p.procurement.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.p2p.procurement.dto.CreatePurchaseOrderRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@ActiveProfiles("test")
@DisplayName("PurchaseOrder API Integration Tests")
class PurchaseOrderControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    // ─── Integration Test 1: Create PO ≤ $10,000 → APPROVED ─────────────────
    @Test
    @DisplayName("POST /api/purchase-orders with amount ≤ $10,000 returns 201 and status APPROVED")
    void createPO_smallAmount_returns201Approved() throws Exception {
        CreatePurchaseOrderRequest req = new CreatePurchaseOrderRequest("Acme Corp", new BigDecimal("7500.00"));

        mockMvc.perform(post("/api/purchase-orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status", is("APPROVED")))
                .andExpect(jsonPath("$.vendorName", is("Acme Corp")))
                .andExpect(jsonPath("$.amount", is(7500.00)))
                .andExpect(jsonPath("$.id", notNullValue()));
    }

    // ─── Integration Test 2: Create PO > $10,000 → PENDING_APPROVAL ──────────
    @Test
    @DisplayName("POST /api/purchase-orders with amount > $10,000 returns 201 and PENDING_APPROVAL")
    void createPO_largeAmount_returns201PendingApproval() throws Exception {
        CreatePurchaseOrderRequest req = new CreatePurchaseOrderRequest("BigVendor LLC", new BigDecimal("50000.00"));

        mockMvc.perform(post("/api/purchase-orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status", is("PENDING_APPROVAL")))
                .andExpect(jsonPath("$.vendorName", is("BigVendor LLC")));
    }

    // ─── Integration Test 3: Approve a PENDING_APPROVAL PO ───────────────────
    @Test
    @DisplayName("POST /api/purchase-orders/{id}/approve transitions PO to APPROVED")
    void approvePO_pendingApproval_returnsApproved() throws Exception {
        // First create a high-value PO that lands in PENDING_APPROVAL
        CreatePurchaseOrderRequest req = new CreatePurchaseOrderRequest("HighValue Corp", new BigDecimal("25000.00"));

        MvcResult createResult = mockMvc.perform(post("/api/purchase-orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        String responseBody = createResult.getResponse().getContentAsString();
        Long id = objectMapper.readTree(responseBody).get("id").asLong();

        // Now approve it
        mockMvc.perform(post("/api/purchase-orders/{id}/approve", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("APPROVED")))
                .andExpect(jsonPath("$.id", is(id.intValue())));
    }

    // ─── Integration Test 4: Reject a PENDING_APPROVAL PO ───────────────────
    @Test
    @DisplayName("POST /api/purchase-orders/{id}/reject transitions PO to REJECTED")
    void rejectPO_pendingApproval_returnsRejected() throws Exception {
        CreatePurchaseOrderRequest req = new CreatePurchaseOrderRequest("Risky Vendor", new BigDecimal("20000.00"));

        MvcResult createResult = mockMvc.perform(post("/api/purchase-orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        Long id = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/purchase-orders/{id}/reject", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("REJECTED")));
    }

    // ─── Integration Test 5: Validation — missing vendor name returns 400 ─────
    @Test
    @DisplayName("POST /api/purchase-orders without vendorName returns 400 Bad Request")
    void createPO_missingVendorName_returns400() throws Exception {
        CreatePurchaseOrderRequest req = new CreatePurchaseOrderRequest("", new BigDecimal("500.00"));

        mockMvc.perform(post("/api/purchase-orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("Validation Failed")));
    }

    // ─── Integration Test 6: Get non-existent PO returns 404 ─────────────────
    @Test
    @DisplayName("GET /api/purchase-orders/9999 returns 404 with structured error body")
    void getPO_notFound_returns404() throws Exception {
        mockMvc.perform(get("/api/purchase-orders/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", containsString("9999")));
    }
}
