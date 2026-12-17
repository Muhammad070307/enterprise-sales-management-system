
package com.esms.suppliers;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SupplierRequest(

        @NotBlank(message = "Supplier name is required")
        @Size(max = 150)
        String supplierName,

        @Size(max = 150)
        String contactPerson,

        @Email(message = "Enter a valid email address")
        @Size(max = 150)
        String email,

        @Size(max = 30)
        String phone,

        @Size(max = 500)
        String address,

        @Size(max = 50)
        String taxNumber,

        @Size(max = 1000)
        String notes,

        Boolean active
) {
}
