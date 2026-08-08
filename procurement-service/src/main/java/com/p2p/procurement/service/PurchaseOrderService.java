package com.p2p.procurement.service;

import com.p2p.procurement.dto.CreatePurchaseOrderRequest;
import com.p2p.procurement.dto.PurchaseOrderResponse;
import com.p2p.procurement.entity.PurchaseOrder;
import com.p2p.procurement.enums.POStatus;
import com.p2p.procurement.exception.BusinessRuleException;
import com.p2p.procurement.exception.ResourceNotFoundException;
import com.p2p.procurement.repository.PurchaseOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class PurchaseOrderService {

    /** POs above this threshold need a second-level approval. */
    private static final BigDecimal APPROVAL_THRESHOLD = new BigDecimal("10000.00");

    private final PurchaseOrderRepository purchaseOrderRepository;

    // Constructor-based injection — no field @Autowired
    public PurchaseOrderService(PurchaseOrderRepository purchaseOrderRepository) {
        this.purchaseOrderRepository = purchaseOrderRepository;
    }

    /**
     * Creates a new PurchaseOrder.
     * Business rule:
     *   - amount <= $10,000  → status = APPROVED (auto-approved)
     *   - amount >  $10,000  → status = PENDING_APPROVAL (needs 2nd-level sign-off)
     */
    public PurchaseOrderResponse createPurchaseOrder(CreatePurchaseOrderRequest request) {
        POStatus initialStatus = request.getAmount().compareTo(APPROVAL_THRESHOLD) <= 0
                ? POStatus.APPROVED
                : POStatus.PENDING_APPROVAL;

        PurchaseOrder po = new PurchaseOrder(
                request.getVendorName(),
                request.getAmount(),
                initialStatus
        );
        PurchaseOrder saved = purchaseOrderRepository.save(po);
        return PurchaseOrderResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PurchaseOrderResponse getPurchaseOrderById(Long id) {
        PurchaseOrder po = purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrder", id));
        return PurchaseOrderResponse.from(po);
    }

    @Transactional(readOnly = true)
    public List<PurchaseOrderResponse> getPurchaseOrdersByStatus(POStatus status) {
        return purchaseOrderRepository.findByStatus(status).stream()
                .map(PurchaseOrderResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<PurchaseOrderResponse> getAllPurchaseOrders() {
        return purchaseOrderRepository.findAll().stream()
                .map(PurchaseOrderResponse::from)
                .collect(Collectors.toList());
    }

    /**
     * Approves a PurchaseOrder.
     * Only POs in PENDING_APPROVAL status can be approved.
     */
    public PurchaseOrderResponse approvePurchaseOrder(Long id) {
        PurchaseOrder po = purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrder", id));

        if (po.getStatus() != POStatus.PENDING_APPROVAL) {
            throw new BusinessRuleException(
                    "PurchaseOrder " + id + " is in status '" + po.getStatus()
                    + "' and cannot be approved. Only PENDING_APPROVAL orders can be approved."
            );
        }

        po.setStatus(POStatus.APPROVED);
        return PurchaseOrderResponse.from(purchaseOrderRepository.save(po));
    }

    /**
     * Rejects a PurchaseOrder.
     * Only POs in PENDING_APPROVAL status can be rejected.
     */
    public PurchaseOrderResponse rejectPurchaseOrder(Long id) {
        PurchaseOrder po = purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrder", id));

        if (po.getStatus() != POStatus.PENDING_APPROVAL) {
            throw new BusinessRuleException(
                    "PurchaseOrder " + id + " is in status '" + po.getStatus()
                    + "' and cannot be rejected. Only PENDING_APPROVAL orders can be rejected."
            );
        }

        po.setStatus(POStatus.REJECTED);
        return PurchaseOrderResponse.from(purchaseOrderRepository.save(po));
    }

    public void clearAll() {
        purchaseOrderRepository.deleteAll();
    }
}
