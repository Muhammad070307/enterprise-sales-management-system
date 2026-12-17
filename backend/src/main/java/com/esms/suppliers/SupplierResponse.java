
package com.esms.suppliers;

import java.time.LocalDateTime;

public record SupplierResponse(
        Long id,
        String supplierCode,
        String supplierName,
        String contactPerson,
        String email,
        String phone,
        String address,
        String taxNumber,
        String notes,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
