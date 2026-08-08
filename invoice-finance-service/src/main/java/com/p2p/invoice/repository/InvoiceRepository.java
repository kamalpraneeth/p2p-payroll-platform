package com.p2p.invoice.repository;

import com.p2p.invoice.entity.Invoice;
import com.p2p.invoice.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    List<Invoice> findByPaymentStatus(PaymentStatus status);
    List<Invoice> findByPurchaseOrderId(Long purchaseOrderId);
}
