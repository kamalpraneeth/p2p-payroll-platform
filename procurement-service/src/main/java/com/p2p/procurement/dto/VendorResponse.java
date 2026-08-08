package com.p2p.procurement.dto;

import com.p2p.procurement.entity.Vendor;

public class VendorResponse {

    private Long id;
    private String name;
    private String taxId;
    private String bankDetails;

    // Constructors
    public VendorResponse() {}

    public VendorResponse(Long id, String name, String taxId, String bankDetails) {
        this.id = id;
        this.name = name;
        this.taxId = taxId;
        this.bankDetails = bankDetails;
    }

    /** Factory method – converts JPA entity to response DTO. */
    public static VendorResponse from(Vendor vendor) {
        return new VendorResponse(
                vendor.getId(),
                vendor.getName(),
                vendor.getTaxId(),
                vendor.getBankDetails()
        );
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getTaxId() { return taxId; }
    public void setTaxId(String taxId) { this.taxId = taxId; }

    public String getBankDetails() { return bankDetails; }
    public void setBankDetails(String bankDetails) { this.bankDetails = bankDetails; }
}
