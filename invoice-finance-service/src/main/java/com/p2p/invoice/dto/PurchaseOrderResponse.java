package com.p2p.invoice.dto;

import com.p2p.invoice.enums.PaymentStatus;

/**
 * Mirror DTO for deserializing the PurchaseOrder response from procurement-service.
 * Only includes the fields this service actually needs.
 */
public class PurchaseOrderResponse {

    private Long id;
    private String vendorName;
    private String status;  // String so we don't depend on procurement's enum class

    public PurchaseOrderResponse() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getVendorName() { return vendorName; }
    public void setVendorName(String vendorName) { this.vendorName = vendorName; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
