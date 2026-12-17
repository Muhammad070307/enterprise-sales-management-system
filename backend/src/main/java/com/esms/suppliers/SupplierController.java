
package com.esms.suppliers;

import com.esms.common.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/suppliers")
public class SupplierController {

    private final SupplierService supplierService;

    public SupplierController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('suppliers.create')")
    public ApiResponse<SupplierResponse> createSupplier(
            @Valid @RequestBody SupplierRequest request
    ) {
        return ApiResponse.success(
                "Supplier created successfully.",
                supplierService.createSupplier(request)
        );
    }

    @GetMapping
    @PreAuthorize("hasAuthority('suppliers.view')")
    public ApiResponse<List<SupplierResponse>> getAllSuppliers(
            @RequestParam(required = false) String search
    ) {
        return ApiResponse.success(
                "Suppliers retrieved successfully.",
                supplierService.getAllSuppliers(search)
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('suppliers.view')")
    public ApiResponse<SupplierResponse> getSupplierById(
            @PathVariable Long id
    ) {
        return ApiResponse.success(
                "Supplier retrieved successfully.",
                supplierService.getSupplierById(id)
        );
    }

    @GetMapping("/code/{supplierCode}")
    @PreAuthorize("hasAuthority('suppliers.view')")
    public ApiResponse<SupplierResponse> getSupplierByCode(
            @PathVariable String supplierCode
    ) {
        return ApiResponse.success(
                "Supplier retrieved successfully.",
                supplierService.getSupplierByCode(supplierCode)
        );
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('suppliers.update')")
    public ApiResponse<SupplierResponse> updateSupplier(
            @PathVariable Long id,
            @Valid @RequestBody SupplierRequest request
    ) {
        return ApiResponse.success(
                "Supplier updated successfully.",
                supplierService.updateSupplier(id, request)
        );
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('suppliers.update')")
    public ApiResponse<SupplierResponse> updateSupplierStatus(
            @PathVariable Long id,
            @RequestParam boolean active
    ) {
        return ApiResponse.success(
                "Supplier status updated successfully.",
                supplierService.updateSupplierStatus(id, active)
        );
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('suppliers.delete')")
    public ApiResponse<Void> deleteSupplier(
            @PathVariable Long id
    ) {
        supplierService.deleteSupplier(id);

        return ApiResponse.success(
                "Supplier deleted successfully.",
                null
        );
    }
}
