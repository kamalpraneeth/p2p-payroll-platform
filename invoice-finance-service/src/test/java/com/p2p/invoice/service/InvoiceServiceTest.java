package com.p2p.invoice.service;

import com.p2p.invoice.dto.CreateInvoiceRequest;
import com.p2p.invoice.dto.InvoiceResponse;
import com.p2p.invoice.dto.PurchaseOrderResponse;
import com.p2p.invoice.entity.Invoice;
import com.p2p.invoice.enums.PaymentStatus;
import com.p2p.invoice.exception.BusinessRuleException;
import com.p2p.invoice.exception.ExternalServiceException;
import com.p2p.invoice.exception.ResourceNotFoundException;
import com.p2p.invoice.repository.InvoiceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("InvoiceService Unit Tests")
class InvoiceServiceTest {

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private RestTemplate restTemplate;

    // InvoiceService is created manually to inject the mock URL
    private InvoiceService invoiceService;

    private static final String PROCUREMENT_URL = "http://localhost:8081";

    @BeforeEach
    void setUp() {
        invoiceService = new InvoiceService(invoiceRepository, restTemplate, PROCUREMENT_URL);
    }

    private Invoice buildInvoice(Long id, Long poId, PaymentStatus status) {
        Invoice inv = new Invoice(poId, new BigDecimal("5000.00"),
                LocalDate.now().plusDays(30), status);
        inv.setId(id);
        inv.setCreatedDate(LocalDateTime.now());
        return inv;
    }

    private PurchaseOrderResponse buildPOResponse(Long id, String status) {
        PurchaseOrderResponse po = new PurchaseOrderResponse();
        po.setId(id);
        po.setStatus(status);
        return po;
    }

    // ─── Test 1: Create invoice when PO is APPROVED ───────────────────────────
    @Test
    @DisplayName("Creating invoice against APPROVED PO should succeed")
    void createInvoice_approvedPO_shouldSucceed() {
        PurchaseOrderResponse po = buildPOResponse(1L, "APPROVED");
        when(restTemplate.getForEntity(anyString(), eq(PurchaseOrderResponse.class)))
                .thenReturn(ResponseEntity.ok(po));

        Invoice saved = buildInvoice(1L, 1L, PaymentStatus.UNPAID);
        when(invoiceRepository.save(any(Invoice.class))).thenReturn(saved);

        CreateInvoiceRequest req = new CreateInvoiceRequest(1L, new BigDecimal("5000.00"),
                LocalDate.now().plusDays(30));

        InvoiceResponse response = invoiceService.createInvoice(req);

        assertThat(response.getPaymentStatus()).isEqualTo(PaymentStatus.UNPAID);
        assertThat(response.getPurchaseOrderId()).isEqualTo(1L);
        verify(invoiceRepository).save(any(Invoice.class));
    }

    // ─── Test 2: Create invoice when PO is PENDING_APPROVAL → blocked ─────────
    @Test
    @DisplayName("Creating invoice against PENDING_APPROVAL PO should throw BusinessRuleException")
    void createInvoice_pendingApprovalPO_shouldThrow() {
        PurchaseOrderResponse po = buildPOResponse(2L, "PENDING_APPROVAL");
        when(restTemplate.getForEntity(anyString(), eq(PurchaseOrderResponse.class)))
                .thenReturn(ResponseEntity.ok(po));

        CreateInvoiceRequest req = new CreateInvoiceRequest(2L, new BigDecimal("5000.00"),
                LocalDate.now().plusDays(30));

        assertThatThrownBy(() -> invoiceService.createInvoice(req))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("PENDING_APPROVAL")
                .hasMessageContaining("APPROVED");

        verify(invoiceRepository, never()).save(any());
    }

    // ─── Test 3: Create invoice when PO is REJECTED → blocked ─────────────────
    @Test
    @DisplayName("Creating invoice against REJECTED PO should throw BusinessRuleException")
    void createInvoice_rejectedPO_shouldThrow() {
        PurchaseOrderResponse po = buildPOResponse(3L, "REJECTED");
        when(restTemplate.getForEntity(anyString(), eq(PurchaseOrderResponse.class)))
                .thenReturn(ResponseEntity.ok(po));

        CreateInvoiceRequest req = new CreateInvoiceRequest(3L, new BigDecimal("5000.00"),
                LocalDate.now().plusDays(30));

        assertThatThrownBy(() -> invoiceService.createInvoice(req))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("REJECTED");
    }

    // ─── Test 4: procurement-service returns 404 for PO ──────────────────────
    @Test
    @DisplayName("Creating invoice for non-existent PO should throw BusinessRuleException (404 from upstream)")
    void createInvoice_poNotFound_shouldThrowBusinessRule() {
        when(restTemplate.getForEntity(anyString(), eq(PurchaseOrderResponse.class)))
                .thenThrow(HttpClientErrorException.NotFound.class);

        CreateInvoiceRequest req = new CreateInvoiceRequest(999L, new BigDecimal("5000.00"),
                LocalDate.now().plusDays(30));

        assertThatThrownBy(() -> invoiceService.createInvoice(req))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("does not exist");

        verify(invoiceRepository, never()).save(any());
    }

    // ─── Test 5: procurement-service is down → ExternalServiceException ───────
    @Test
    @DisplayName("Network failure calling procurement-service should throw ExternalServiceException")
    void createInvoice_procurementDown_shouldThrowExternalServiceException() {
        when(restTemplate.getForEntity(anyString(), eq(PurchaseOrderResponse.class)))
                .thenThrow(new ResourceAccessException("Connection refused"));

        CreateInvoiceRequest req = new CreateInvoiceRequest(1L, new BigDecimal("5000.00"),
                LocalDate.now().plusDays(30));

        assertThatThrownBy(() -> invoiceService.createInvoice(req))
                .isInstanceOf(ExternalServiceException.class)
                .hasMessageContaining("unreachable");
    }

    // ─── Test 6: Mark UNPAID invoice as PAID ──────────────────────────────────
    @Test
    @DisplayName("Marking an UNPAID invoice as PAID should succeed")
    void markAsPaid_unpaidInvoice_shouldSetPaid() {
        Invoice invoice = buildInvoice(10L, 1L, PaymentStatus.UNPAID);
        Invoice paidInvoice = buildInvoice(10L, 1L, PaymentStatus.PAID);

        when(invoiceRepository.findById(10L)).thenReturn(Optional.of(invoice));
        when(invoiceRepository.save(invoice)).thenReturn(paidInvoice);

        InvoiceResponse response = invoiceService.markAsPaid(10L);

        assertThat(response.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
    }

    // ─── Test 7: Mark already-PAID invoice as PAID → BusinessRuleException ────
    @Test
    @DisplayName("Marking an already-PAID invoice as paid should throw BusinessRuleException")
    void markAsPaid_alreadyPaid_shouldThrow() {
        Invoice invoice = buildInvoice(11L, 1L, PaymentStatus.PAID);

        when(invoiceRepository.findById(11L)).thenReturn(Optional.of(invoice));

        assertThatThrownBy(() -> invoiceService.markAsPaid(11L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already");

        verify(invoiceRepository, never()).save(any());
    }

    // ─── Test 8: Mark non-existent invoice as PAID → ResourceNotFoundException
    @Test
    @DisplayName("Marking a non-existent invoice as paid should throw ResourceNotFoundException")
    void markAsPaid_notFound_shouldThrow() {
        when(invoiceRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> invoiceService.markAsPaid(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("999");
    }

    // ─── Test 9: Get all invoices delegates to repository ────────────────────
    @Test
    @DisplayName("Getting all invoices returns mapped DTOs")
    void getAllInvoices_shouldReturnAll() {
        Invoice inv1 = buildInvoice(1L, 1L, PaymentStatus.UNPAID);
        Invoice inv2 = buildInvoice(2L, 2L, PaymentStatus.PAID);

        when(invoiceRepository.findAll()).thenReturn(List.of(inv1, inv2));

        List<InvoiceResponse> result = invoiceService.getAllInvoices();

        assertThat(result).hasSize(2);
        verify(invoiceRepository).findAll();
    }

    // ─── Test 10: Get invoice by id not found ────────────────────────────────
    @Test
    @DisplayName("Getting a non-existent invoice by ID throws ResourceNotFoundException")
    void getInvoiceById_notFound_shouldThrow() {
        when(invoiceRepository.findById(88L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> invoiceService.getInvoiceById(88L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("88");
    }
}
