
package com.esms.suppliers;

import com.esms.common.exception.ResourceNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class SupplierService {

    private final SupplierRepository supplierRepository;

    public SupplierService(SupplierRepository supplierRepository) {
        this.supplierRepository = supplierRepository;
    }

    public SupplierResponse createSupplier(SupplierRequest request) {
        String email = normalizeEmail(request.email());
        String taxNumber = clean(request.taxNumber());

        if (email != null && supplierRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException(
                    "A supplier with this email address already exists."
            );
        }

        if (taxNumber != null
                && supplierRepository.existsByTaxNumberIgnoreCase(taxNumber)) {
            throw new IllegalArgumentException(
                    "A supplier with this tax number already exists."
            );
        }

        Supplier supplier = new Supplier();
        supplier.setSupplierCode(generateSupplierCode());

        applyRequest(supplier, request, email, taxNumber);
        supplier.setActive(request.active() == null || request.active());

        return toResponse(supplierRepository.save(supplier));
    }

    @Transactional(readOnly = true)
    public List<SupplierResponse> getAllSuppliers(String search) {
        List<Supplier> suppliers;

        if (search == null || search.isBlank()) {
            suppliers = supplierRepository.findAll();
        } else {
            String term = search.trim();

            suppliers = supplierRepository
                    .findBySupplierNameContainingIgnoreCaseOrContactPersonContainingIgnoreCaseOrEmailContainingIgnoreCaseOrPhoneContainingIgnoreCaseOrSupplierCodeContainingIgnoreCase(
                            term, term, term, term, term
                    );
        }

        return suppliers.stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public SupplierResponse getSupplierById(Long id) {
        return toResponse(findSupplier(id));
    }

    @Transactional(readOnly = true)
    public SupplierResponse getSupplierByCode(String supplierCode) {
        Supplier supplier = supplierRepository
                .findBySupplierCodeIgnoreCase(supplierCode.trim())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Supplier not found with code: " + supplierCode
                ));

        return toResponse(supplier);
    }

    public SupplierResponse updateSupplier(
            Long id,
            SupplierRequest request
    ) {
        Supplier supplier = findSupplier(id);

        String email = normalizeEmail(request.email());
        String taxNumber = clean(request.taxNumber());

        if (email != null
                && supplierRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new IllegalArgumentException(
                    "Another supplier already uses this email address."
            );
        }

        if (taxNumber != null
                && supplierRepository.existsByTaxNumberIgnoreCaseAndIdNot(
                        taxNumber, id
                )) {
            throw new IllegalArgumentException(
                    "Another supplier already uses this tax number."
            );
        }

        applyRequest(supplier, request, email, taxNumber);

        if (request.active() != null) {
            supplier.setActive(request.active());
        }

        return toResponse(supplierRepository.save(supplier));
    }

    public SupplierResponse updateSupplierStatus(Long id, boolean active) {
        Supplier supplier = findSupplier(id);
        supplier.setActive(active);

        return toResponse(supplierRepository.save(supplier));
    }

    public void deleteSupplier(Long id) {
        Supplier supplier = findSupplier(id);

        try {
            supplierRepository.delete(supplier);
            supplierRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Supplier cannot be deleted because business records depend on it."
            );
        }
    }
    private Supplier findSupplier(Long id) {
        return supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Supplier not found with ID: " + id
                ));
    }

    private void applyRequest(
            Supplier supplier,
            SupplierRequest request,
            String email,
            String taxNumber
    ) {
        supplier.setSupplierName(request.supplierName().trim());
        supplier.setContactPerson(clean(request.contactPerson()));
        supplier.setEmail(email);
        supplier.setPhone(clean(request.phone()));
        supplier.setAddress(clean(request.address()));
        supplier.setTaxNumber(taxNumber);
        supplier.setNotes(clean(request.notes()));
    }

    private String generateSupplierCode() {
        return "SUP-" + UUID.randomUUID()
                .toString()
                .substring(0, 8)
                .toUpperCase();
    }

    private String normalizeEmail(String email) {
        String cleaned = clean(email);
        return cleaned == null ? null : cleaned.toLowerCase();
    }

    private String clean(String value) {
        return value == null || value.isBlank()
                ? null
                : value.trim();
    }

    private SupplierResponse toResponse(Supplier supplier) {
        return new SupplierResponse(
                supplier.getId(),
                supplier.getSupplierCode(),
                supplier.getSupplierName(),
                supplier.getContactPerson(),
                supplier.getEmail(),
                supplier.getPhone(),
                supplier.getAddress(),
                supplier.getTaxNumber(),
                supplier.getNotes(),
                supplier.isActive(),
                supplier.getCreatedAt(),
                supplier.getUpdatedAt()
        );
    }
}
