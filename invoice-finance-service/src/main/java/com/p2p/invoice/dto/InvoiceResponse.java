package com.p2p.invoice.dto;

import com.p2p.invoice.entity.Invoice;
import com.p2p.invoice.enums.PaymentStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class InvoiceResponse {

    private Long id;
    private Long purchaseOrderId;
    private BigDecimal amount;
    private LocalDate dueDate;
    private PaymentStatus paymentStatus;
    private LocalDateTime createdDate;

    public InvoiceResponse() {}

    public InvoiceResponse(Long id, Long purchaseOrderId, BigDecimal amount,
                            LocalDate dueDate, PaymentStatus paymentStatus, LocalDateTime createdDate) {
        this.id = id;
        this.purchaseOrderId = purchaseOrderId;
        this.amount = amount;
        this.dueDate = dueDate;
        this.paymentStatus = paymentStatus;
        this.createdDate = createdDate;
    }

    public static InvoiceResponse from(Invoice invoice) {
        return new InvoiceResponse(
                invoice.getId(),
                invoice.getPurchaseOrderId(),
                invoice.getAmount(),
                invoice.getDueDate(),
                invoice.getPaymentStatus(),
                invoice.getCreatedDate()
        );
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getPurchaseOrderId() { return purchaseOrderId; }
    public void setPurchaseOrderId(Long purchaseOrderId) { this.purchaseOrderId = purchaseOrderId; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }

    public PaymentStatus getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(PaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }

    public LocalDateTime getCreatedDate() { return createdDate; }
    public void setCreatedDate(LocalDateTime createdDate) { this.createdDate = createdDate; }
}
