package com.esms.customers;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CustomerRequest(

        @NotBlank(message = "Customer full name is required")
        @Size(max = 150)
        String fullName,

        @Size(max = 150)
        String companyName,

        @Email(message = "Enter a valid email address")
        @Size(max = 150)
        String email,

        @Size(max = 30)
        String phone,

        @Size(max = 500)
        String address,

        @Size(max = 1000)
        String notes,

        Boolean active
) {
}