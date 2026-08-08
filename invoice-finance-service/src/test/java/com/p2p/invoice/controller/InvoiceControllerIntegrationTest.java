package com.p2p.invoice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.p2p.invoice.dto.CreateInvoiceRequest;
import com.p2p.invoice.dto.PurchaseOrderResponse;
import com.p2p.invoice.service.InvoiceService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@ActiveProfiles("test")
@DisplayName("Invoice API Integration Tests")
class InvoiceControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * Mock the RestTemplate so the integration tests don't require
     * procurement-service to be running. We control what it returns.
     */
    @MockBean
    private RestTemplate restTemplate;

    private void stubApprovedPO(Long poId) {
        PurchaseOrderResponse po = new PurchaseOrderResponse();
        po.setId(poId);
        po.setStatus("APPROVED");
        when(restTemplate.getForEntity(
                ArgumentMatchers.contains("/api/purchase-orders/" + poId),
                eq(PurchaseOrderResponse.class)))
                .thenReturn(ResponseEntity.ok(po));
    }

    private void stubPendingPO(Long poId) {
        PurchaseOrderResponse po = new PurchaseOrderResponse();
        po.setId(poId);
        po.setStatus("PENDING_APPROVAL");
        when(restTemplate.getForEntity(
                ArgumentMatchers.contains("/api/purchase-orders/" + poId),
                eq(PurchaseOrderResponse.class)))
                .thenReturn(ResponseEntity.ok(po));
    }

    // ─── Integration Test 1: Create invoice against APPROVED PO → 201 ────────
    @Test
    @DisplayName("POST /api/invoices with APPROVED PO returns 201 UNPAID invoice")
    void createInvoice_approvedPO_returns201() throws Exception {
        stubApprovedPO(1L);

        CreateInvoiceRequest req = new CreateInvoiceRequest(
                1L,
                new BigDecimal("5000.00"),
                LocalDate.now().plusDays(30)
        );

        mockMvc.perform(post("/api/invoices")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.paymentStatus", is("UNPAID")))
                .andExpect(jsonPath("$.purchaseOrderId", is(1)))
                .andExpect(jsonPath("$.id", notNullValue()));
    }

    // ─── Integration Test 2: Create invoice against PENDING PO → 422 ─────────
    @Test
    @DisplayName("POST /api/invoices with PENDING_APPROVAL PO returns 422")
    void createInvoice_pendingPO_returns422() throws Exception {
        stubPendingPO(2L);

        CreateInvoiceRequest req = new CreateInvoiceRequest(
                2L,
                new BigDecimal("5000.00"),
                LocalDate.now().plusDays(30)
        );

        mockMvc.perform(post("/api/invoices")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error", is("Business Rule Violation")))
                .andExpect(jsonPath("$.message", containsString("APPROVED")));
    }

    // ─── Integration Test 3: Mark invoice as paid ─────────────────────────────
    @Test
    @DisplayName("POST /api/invoices/{id}/pay marks invoice as PAID")
    void markAsPaid_existingInvoice_returnsPaid() throws Exception {
        stubApprovedPO(3L);

        // Create an invoice first
        CreateInvoiceRequest req = new CreateInvoiceRequest(
                3L,
                new BigDecimal("3000.00"),
                LocalDate.now().plusDays(15)
        );
        MvcResult created = mockMvc.perform(post("/api/invoices")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        Long invoiceId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        // Now pay it
        mockMvc.perform(post("/api/invoices/{id}/pay", invoiceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus", is("PAID")));
    }

    // ─── Integration Test 4: Validation — missing poId returns 400 ───────────
    @Test
    @DisplayName("POST /api/invoices without purchaseOrderId returns 400")
    void createInvoice_missingPoId_returns400() throws Exception {
        String badBody = """
                {
                  "amount": 5000.00,
                  "dueDate": "%s"
                }
                """.formatted(LocalDate.now().plusDays(10));

        mockMvc.perform(post("/api/invoices")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("Validation Failed")));
    }

    // ─── Integration Test 5: Get non-existent invoice returns 404 ────────────
    @Test
    @DisplayName("GET /api/invoices/9999 returns 404 Not Found")
    void getInvoice_notFound_returns404() throws Exception {
        mockMvc.perform(get("/api/invoices/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));
    }

    // ─── Integration Test 6: List all invoices returns array ─────────────────
    @Test
    @DisplayName("GET /api/invoices returns JSON array")
    void listInvoices_returnsArray() throws Exception {
        mockMvc.perform(get("/api/invoices"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", isA(java.util.List.class)));
    }
}
