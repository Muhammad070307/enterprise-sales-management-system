
package com.esms.users;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserCreateRequest(

        @NotBlank(message = "Full name is required.")
        @Size(max = 150, message = "Full name cannot exceed 150 characters.")
        String fullName,

        @NotBlank(message = "Email is required.")
        @Email(message = "Enter a valid email address.")
        @Size(max = 150)
        String email,

        @NotBlank(message = "Password is required.")
        @Size(min = 12, max = 72,
                message = "Password must contain between 12 and 72 characters.")
        String password,

        @NotBlank(message = "Role is required.")
        @Pattern(
                regexp = "SUPER_ADMIN|SALES_MANAGER|SALES_REPRESENTATIVE|CASHIER",
                message = "Select a valid system role."
        )
        String roleCode
) {
}
