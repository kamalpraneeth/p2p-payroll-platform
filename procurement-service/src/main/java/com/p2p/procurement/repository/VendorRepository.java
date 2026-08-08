package com.p2p.procurement.repository;

import com.p2p.procurement.entity.Vendor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface VendorRepository extends JpaRepository<Vendor, Long> {
    boolean existsByTaxId(String taxId);
}
