package com.p2p.procurement.dto;

import jakarta.validation.constraints.NotBlank;

public class CreateVendorRequest {

    @NotBlank(message = "Vendor name is required")
    private String name;

    @NotBlank(message = "Tax ID is required")
    private String taxId;

    private String bankDetails;

    // Constructors
    public CreateVendorRequest() {}

    public CreateVendorRequest(String name, String taxId, String bankDetails) {
        this.name = name;
        this.taxId = taxId;
        this.bankDetails = bankDetails;
    }

    // Getters and Setters
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getTaxId() { return taxId; }
    public void setTaxId(String taxId) { this.taxId = taxId; }

    public String getBankDetails() { return bankDetails; }
    public void setBankDetails(String bankDetails) { this.bankDetails = bankDetails; }
}
