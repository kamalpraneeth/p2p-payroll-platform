package com.p2p.procurement.service;

import com.p2p.procurement.dto.CreatePurchaseOrderRequest;
import com.p2p.procurement.dto.PurchaseOrderResponse;
import com.p2p.procurement.entity.PurchaseOrder;
import com.p2p.procurement.enums.POStatus;
import com.p2p.procurement.exception.BusinessRuleException;
import com.p2p.procurement.exception.ResourceNotFoundException;
import com.p2p.procurement.repository.PurchaseOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("PurchaseOrderService Unit Tests")
class PurchaseOrderServiceTest {

    @Mock
    private PurchaseOrderRepository purchaseOrderRepository;

    @InjectMocks
    private PurchaseOrderService purchaseOrderService;

    private PurchaseOrder buildPO(Long id, String vendor, BigDecimal amount, POStatus status) {
        PurchaseOrder po = new PurchaseOrder(vendor, amount, status);
        po.setId(id);
        po.setCreatedDate(LocalDateTime.now());
        return po;
    }

    // ─── Test 1: PO ≤ $10,000 auto-approved ──────────────────────────────────
    @Test
    @DisplayName("Creating PO with amount ≤ $10,000 should auto-approve it")
    void createPO_belowThreshold_shouldAutoApprove() {
        CreatePurchaseOrderRequest req = new CreatePurchaseOrderRequest("Acme Corp", new BigDecimal("5000.00"));
        PurchaseOrder saved = buildPO(1L, "Acme Corp", new BigDecimal("5000.00"), POStatus.APPROVED);

        when(purchaseOrderRepository.save(any(PurchaseOrder.class))).thenReturn(saved);

        PurchaseOrderResponse response = purchaseOrderService.createPurchaseOrder(req);

        assertThat(response.getStatus()).isEqualTo(POStatus.APPROVED);
        verify(purchaseOrderRepository, times(1)).save(any(PurchaseOrder.class));
    }

    // ─── Test 2: PO = exactly $10,000 auto-approved (boundary) ───────────────
    @Test
    @DisplayName("Creating PO with amount exactly $10,000 should auto-approve (boundary)")
    void createPO_exactThreshold_shouldAutoApprove() {
        CreatePurchaseOrderRequest req = new CreatePurchaseOrderRequest("Beta Ltd", new BigDecimal("10000.00"));
        PurchaseOrder saved = buildPO(2L, "Beta Ltd", new BigDecimal("10000.00"), POStatus.APPROVED);

        when(purchaseOrderRepository.save(any(PurchaseOrder.class))).thenReturn(saved);

        PurchaseOrderResponse response = purchaseOrderService.createPurchaseOrder(req);

        assertThat(response.getStatus()).isEqualTo(POStatus.APPROVED);
    }

    // ─── Test 3: PO > $10,000 requires approval ───────────────────────────────
    @Test
    @DisplayName("Creating PO with amount > $10,000 should set status PENDING_APPROVAL")
    void createPO_aboveThreshold_shouldRequireApproval() {
        CreatePurchaseOrderRequest req = new CreatePurchaseOrderRequest("Gamma Inc", new BigDecimal("50000.00"));
        PurchaseOrder saved = buildPO(3L, "Gamma Inc", new BigDecimal("50000.00"), POStatus.PENDING_APPROVAL);

        when(purchaseOrderRepository.save(any(PurchaseOrder.class))).thenReturn(saved);

        PurchaseOrderResponse response = purchaseOrderService.createPurchaseOrder(req);

        assertThat(response.getStatus()).isEqualTo(POStatus.PENDING_APPROVAL);
    }

    // ─── Test 4: Approve PENDING_APPROVAL PO succeeds ────────────────────────
    @Test
    @DisplayName("Approving a PENDING_APPROVAL PO should transition it to APPROVED")
    void approvePO_pendingApproval_shouldSetApproved() {
        PurchaseOrder po = buildPO(4L, "Delta Corp", new BigDecimal("25000.00"), POStatus.PENDING_APPROVAL);
        PurchaseOrder approved = buildPO(4L, "Delta Corp", new BigDecimal("25000.00"), POStatus.APPROVED);

        when(purchaseOrderRepository.findById(4L)).thenReturn(Optional.of(po));
        when(purchaseOrderRepository.save(any(PurchaseOrder.class))).thenReturn(approved);

        PurchaseOrderResponse response = purchaseOrderService.approvePurchaseOrder(4L);

        assertThat(response.getStatus()).isEqualTo(POStatus.APPROVED);
        verify(purchaseOrderRepository).save(po);
    }

    // ─── Test 5: Approving an already-APPROVED PO throws BusinessRuleException ─
    @Test
    @DisplayName("Approving an already-APPROVED PO should throw BusinessRuleException")
    void approvePO_alreadyApproved_shouldThrow() {
        PurchaseOrder po = buildPO(5L, "Epsilon LLC", new BigDecimal("5000.00"), POStatus.APPROVED);

        when(purchaseOrderRepository.findById(5L)).thenReturn(Optional.of(po));

        assertThatThrownBy(() -> purchaseOrderService.approvePurchaseOrder(5L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("APPROVED");

        verify(purchaseOrderRepository, never()).save(any());
    }

    // ─── Test 6: Reject PENDING_APPROVAL PO succeeds ─────────────────────────
    @Test
    @DisplayName("Rejecting a PENDING_APPROVAL PO should set status REJECTED")
    void rejectPO_pendingApproval_shouldSetRejected() {
        PurchaseOrder po = buildPO(6L, "Zeta Partners", new BigDecimal("30000.00"), POStatus.PENDING_APPROVAL);
        PurchaseOrder rejected = buildPO(6L, "Zeta Partners", new BigDecimal("30000.00"), POStatus.REJECTED);

        when(purchaseOrderRepository.findById(6L)).thenReturn(Optional.of(po));
        when(purchaseOrderRepository.save(any(PurchaseOrder.class))).thenReturn(rejected);

        PurchaseOrderResponse response = purchaseOrderService.rejectPurchaseOrder(6L);

        assertThat(response.getStatus()).isEqualTo(POStatus.REJECTED);
    }

    // ─── Test 7: Get PO by ID – not found throws ResourceNotFoundException ────
    @Test
    @DisplayName("Getting PO by non-existent ID should throw ResourceNotFoundException")
    void getPOById_notFound_shouldThrow() {
        when(purchaseOrderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> purchaseOrderService.getPurchaseOrderById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    // ─── Test 8: List POs by status delegates to repository ──────────────────
    @Test
    @DisplayName("Listing POs by status should return correctly filtered list")
    void getPOsByStatus_shouldReturnFilteredList() {
        PurchaseOrder po1 = buildPO(1L, "A Corp", new BigDecimal("5000"), POStatus.APPROVED);
        PurchaseOrder po2 = buildPO(2L, "B Corp", new BigDecimal("8000"), POStatus.APPROVED);

        when(purchaseOrderRepository.findByStatus(POStatus.APPROVED)).thenReturn(List.of(po1, po2));

        List<PurchaseOrderResponse> result = purchaseOrderService.getPurchaseOrdersByStatus(POStatus.APPROVED);

        assertThat(result).hasSize(2);
        assertThat(result).allMatch(r -> r.getStatus() == POStatus.APPROVED);
        verify(purchaseOrderRepository).findByStatus(POStatus.APPROVED);
    }

    // ─── Test 9: Rejecting an APPROVED PO throws BusinessRuleException ────────
    @Test
    @DisplayName("Rejecting an APPROVED PO should throw BusinessRuleException")
    void rejectPO_alreadyApproved_shouldThrow() {
        PurchaseOrder po = buildPO(9L, "Eta Corp", new BigDecimal("5000.00"), POStatus.APPROVED);

        when(purchaseOrderRepository.findById(9L)).thenReturn(Optional.of(po));

        assertThatThrownBy(() -> purchaseOrderService.rejectPurchaseOrder(9L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("APPROVED");

        verify(purchaseOrderRepository, never()).save(any());
    }

    // ─── Test 10: Get all POs delegates to repository ─────────────────────────
    @Test
    @DisplayName("Getting all POs should return all records from repository")
    void getAllPOs_shouldReturnAll() {
        PurchaseOrder po1 = buildPO(1L, "A", new BigDecimal("1000"), POStatus.APPROVED);
        PurchaseOrder po2 = buildPO(2L, "B", new BigDecimal("50000"), POStatus.PENDING_APPROVAL);

        when(purchaseOrderRepository.findAll()).thenReturn(List.of(po1, po2));

        List<PurchaseOrderResponse> result = purchaseOrderService.getAllPurchaseOrders();

        assertThat(result).hasSize(2);
        verify(purchaseOrderRepository).findAll();
    }
}
