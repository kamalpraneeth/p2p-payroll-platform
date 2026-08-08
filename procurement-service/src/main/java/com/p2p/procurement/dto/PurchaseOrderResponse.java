package com.p2p.procurement.dto;

import com.p2p.procurement.entity.PurchaseOrder;
import com.p2p.procurement.enums.POStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PurchaseOrderResponse {

    private Long id;
    private String vendorName;
    private BigDecimal amount;
    private POStatus status;
    private LocalDateTime createdDate;

    // Constructors
    public PurchaseOrderResponse() {}

    public PurchaseOrderResponse(Long id, String vendorName, BigDecimal amount,
                                  POStatus status, LocalDateTime createdDate) {
        this.id = id;
        this.vendorName = vendorName;
        this.amount = amount;
        this.status = status;
        this.createdDate = createdDate;
    }

    /** Factory method – converts JPA entity to response DTO. */
    public static PurchaseOrderResponse from(PurchaseOrder po) {
        return new PurchaseOrderResponse(
                po.getId(),
                po.getVendorName(),
                po.getAmount(),
                po.getStatus(),
                po.getCreatedDate()
        );
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getVendorName() { return vendorName; }
    public void setVendorName(String vendorName) { this.vendorName = vendorName; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public POStatus getStatus() { return status; }
    public void setStatus(POStatus status) { this.status = status; }

    public LocalDateTime getCreatedDate() { return createdDate; }
    public void setCreatedDate(LocalDateTime createdDate) { this.createdDate = createdDate; }
}
