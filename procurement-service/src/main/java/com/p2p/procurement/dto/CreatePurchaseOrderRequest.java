package com.p2p.procurement.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public class CreatePurchaseOrderRequest {

    @NotBlank(message = "Vendor name is required")
    private String vendorName;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
    private BigDecimal amount;

    // Constructors
    public CreatePurchaseOrderRequest() {}

    public CreatePurchaseOrderRequest(String vendorName, BigDecimal amount) {
        this.vendorName = vendorName;
        this.amount = amount;
    }

    // Getters and Setters
    public String getVendorName() { return vendorName; }
    public void setVendorName(String vendorName) { this.vendorName = vendorName; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
}
