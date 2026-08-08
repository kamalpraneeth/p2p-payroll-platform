package com.p2p.procurement.service;

import com.p2p.procurement.dto.CreateVendorRequest;
import com.p2p.procurement.dto.VendorResponse;
import com.p2p.procurement.entity.Vendor;
import com.p2p.procurement.exception.BusinessRuleException;
import com.p2p.procurement.exception.ResourceNotFoundException;
import com.p2p.procurement.repository.VendorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class VendorService {

    private final VendorRepository vendorRepository;

    public VendorService(VendorRepository vendorRepository) {
        this.vendorRepository = vendorRepository;
    }

    public VendorResponse createVendor(CreateVendorRequest request) {
        if (vendorRepository.existsByTaxId(request.getTaxId())) {
            throw new BusinessRuleException(
                    "A vendor with Tax ID '" + request.getTaxId() + "' already exists."
            );
        }
        Vendor vendor = new Vendor(request.getName(), request.getTaxId(), request.getBankDetails());
        return VendorResponse.from(vendorRepository.save(vendor));
    }

    @Transactional(readOnly = true)
    public List<VendorResponse> getAllVendors() {
        return vendorRepository.findAll().stream()
                .map(VendorResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public VendorResponse getVendorById(Long id) {
        Vendor vendor = vendorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vendor", id));
        return VendorResponse.from(vendor);
    }
}
