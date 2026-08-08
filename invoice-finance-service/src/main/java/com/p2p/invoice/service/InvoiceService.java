package com.p2p.invoice.service;

import com.p2p.invoice.dto.CreateInvoiceRequest;
import com.p2p.invoice.dto.InvoiceResponse;
import com.p2p.invoice.dto.PurchaseOrderResponse;
import com.p2p.invoice.entity.Invoice;
import com.p2p.invoice.enums.PaymentStatus;
import com.p2p.invoice.exception.BusinessRuleException;
import com.p2p.invoice.exception.ExternalServiceException;
import com.p2p.invoice.exception.ResourceNotFoundException;
import com.p2p.invoice.repository.InvoiceRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final RestTemplate restTemplate;
    private final String procurementServiceBaseUrl;

    // Constructor-based injection — procurement URL is externalised to application.yml
    // so it can be overridden in Docker/CI with an environment variable.
    public InvoiceService(
            InvoiceRepository invoiceRepository,
            RestTemplate restTemplate,
            @Value("${procurement.service.base-url}") String procurementServiceBaseUrl) {
        this.invoiceRepository = invoiceRepository;
        this.restTemplate = restTemplate;
        this.procurementServiceBaseUrl = procurementServiceBaseUrl;
    }

    /**
     * Creates an Invoice after validating the referenced PO against procurement-service.
     *
     * Design decisions (interview talking points):
     *  1. We call procurement-service synchronously via RestTemplate — simple and sufficient
     *     for this MVP. In a high-throughput system this would be async with a message broker.
     *  2. HttpClientErrorException (4xx from procurement) is translated to BusinessRuleException.
     *  3. ResourceAccessException (network error / service down) becomes ExternalServiceException
     *     which the global handler returns as HTTP 503 — the caller knows it's not their fault.
     *  4. The PO status check ("APPROVED") is deliberately string-based so this service has
     *     zero compile-time dependency on procurement-service's enum class.
     */
    public InvoiceResponse createInvoice(CreateInvoiceRequest request) {
        PurchaseOrderResponse po = fetchAndValidatePurchaseOrder(request.getPurchaseOrderId());

        // Guard: PO must be in APPROVED status before an invoice can be raised
        if (!"APPROVED".equalsIgnoreCase(po.getStatus())) {
            throw new BusinessRuleException(
                    "Cannot create invoice: Purchase Order " + request.getPurchaseOrderId()
                    + " has status '" + po.getStatus() + "'. Only APPROVED purchase orders "
                    + "can be invoiced. Please get the PO approved first."
            );
        }

        Invoice invoice = new Invoice(
                request.getPurchaseOrderId(),
                request.getAmount(),
                request.getDueDate(),
                PaymentStatus.UNPAID
        );
        return InvoiceResponse.from(invoiceRepository.save(invoice));
    }

    /** Marks an invoice as PAID. */
    public InvoiceResponse markAsPaid(Long id) {
        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice", id));

        if (invoice.getPaymentStatus() == PaymentStatus.PAID) {
            throw new BusinessRuleException("Invoice " + id + " is already marked as PAID.");
        }

        invoice.setPaymentStatus(PaymentStatus.PAID);
        return InvoiceResponse.from(invoiceRepository.save(invoice));
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> getAllInvoices() {
        return invoiceRepository.findAll().stream()
                .map(InvoiceResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public InvoiceResponse getInvoiceById(Long id) {
        return invoiceRepository.findById(id)
                .map(InvoiceResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice", id));
    }

    // ─── Private helpers ─────────────────────────────────────────────────────

    /**
     * Calls procurement-service REST API to fetch the PurchaseOrder.
     * Handles both client errors (4xx) and connectivity failures gracefully.
     */
    private PurchaseOrderResponse fetchAndValidatePurchaseOrder(Long poId) {
        String url = procurementServiceBaseUrl + "/api/purchase-orders/" + poId;
        try {
            ResponseEntity<PurchaseOrderResponse> resp =
                    restTemplate.getForEntity(url, PurchaseOrderResponse.class);
            if (resp.getBody() == null) {
                throw new ExternalServiceException(
                        "procurement-service returned an empty response for PO id: " + poId);
            }
            return resp.getBody();
        } catch (HttpClientErrorException.NotFound ex) {
            // PO doesn't exist in procurement-service
            throw new BusinessRuleException(
                    "Purchase Order " + poId + " does not exist in procurement-service. "
                    + "Create and approve the PO before raising an invoice.");
        } catch (HttpClientErrorException ex) {
            throw new BusinessRuleException(
                    "procurement-service rejected the request for PO " + poId
                    + ": " + ex.getStatusCode() + " — " + ex.getResponseBodyAsString());
        } catch (ResourceAccessException ex) {
            // Network error / service is down
            throw new ExternalServiceException(
                    "procurement-service is unreachable. "
                    + "Ensure it is running at: " + procurementServiceBaseUrl, ex);
        }
    }

    public void clearAll() {
        invoiceRepository.deleteAll();
    }
}
