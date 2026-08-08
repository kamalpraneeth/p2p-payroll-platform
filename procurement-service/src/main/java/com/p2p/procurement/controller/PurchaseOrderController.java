package com.p2p.procurement.controller;

import com.p2p.procurement.dto.CreatePurchaseOrderRequest;
import com.p2p.procurement.dto.PurchaseOrderResponse;
import com.p2p.procurement.enums.POStatus;
import com.p2p.procurement.service.PurchaseOrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/purchase-orders")
@Tag(name = "Purchase Orders", description = "Procure-to-Pay – Purchase Order management")
public class PurchaseOrderController {

    private final PurchaseOrderService purchaseOrderService;

    public PurchaseOrderController(PurchaseOrderService purchaseOrderService) {
        this.purchaseOrderService = purchaseOrderService;
    }

    @PostMapping
    @Operation(summary = "Create a new Purchase Order",
               description = "Amount ≤ $10,000 auto-approves; amount > $10,000 requires second-level approval.")
    public ResponseEntity<PurchaseOrderResponse> createPurchaseOrder(
            @Valid @RequestBody CreatePurchaseOrderRequest request) {
        PurchaseOrderResponse response = purchaseOrderService.createPurchaseOrder(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a Purchase Order by ID")
    public ResponseEntity<PurchaseOrderResponse> getPurchaseOrderById(
            @PathVariable Long id) {
        return ResponseEntity.ok(purchaseOrderService.getPurchaseOrderById(id));
    }

    @GetMapping
    @Operation(summary = "List Purchase Orders",
               description = "Returns all POs, optionally filtered by status query param.")
    public ResponseEntity<List<PurchaseOrderResponse>> listPurchaseOrders(
            @Parameter(description = "Filter by status: DRAFT, PENDING_APPROVAL, APPROVED, REJECTED")
            @RequestParam(required = false) POStatus status) {
        if (status != null) {
            return ResponseEntity.ok(purchaseOrderService.getPurchaseOrdersByStatus(status));
        }
        return ResponseEntity.ok(purchaseOrderService.getAllPurchaseOrders());
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Approve a Purchase Order",
               description = "Only POs in PENDING_APPROVAL status can be approved.")
    public ResponseEntity<PurchaseOrderResponse> approvePurchaseOrder(
            @PathVariable Long id) {
        return ResponseEntity.ok(purchaseOrderService.approvePurchaseOrder(id));
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Reject a Purchase Order",
               description = "Only POs in PENDING_APPROVAL status can be rejected.")
    public ResponseEntity<PurchaseOrderResponse> rejectPurchaseOrder(
            @PathVariable Long id) {
        return ResponseEntity.ok(purchaseOrderService.rejectPurchaseOrder(id));
    }

    @DeleteMapping("/clear")
    @Operation(summary = "Clear all Purchase Orders",
               description = "Delete all purchase orders from database.")
    public ResponseEntity<Void> clearPurchaseOrders() {
        purchaseOrderService.clearAll();
        return ResponseEntity.noContent().build();
    }
}
