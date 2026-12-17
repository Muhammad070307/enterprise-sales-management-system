
package com.esms.suppliers;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    Optional<Supplier> findBySupplierCodeIgnoreCase(String supplierCode);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    boolean existsByTaxNumberIgnoreCase(String taxNumber);

    boolean existsByTaxNumberIgnoreCaseAndIdNot(String taxNumber, Long id);

    List<Supplier> findBySupplierNameContainingIgnoreCaseOrContactPersonContainingIgnoreCaseOrEmailContainingIgnoreCaseOrPhoneContainingIgnoreCaseOrSupplierCodeContainingIgnoreCase(
            String supplierName,
            String contactPerson,
            String email,
            String phone,
            String supplierCode
    );
}
