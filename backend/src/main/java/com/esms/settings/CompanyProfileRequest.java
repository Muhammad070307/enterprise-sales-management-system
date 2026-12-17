
package com.esms.settings;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CompanyProfileRequest(

        @NotBlank
        @Size(max = 150)
        String companyName,

        @Size(max = 150)
        String legalName,

        @Size(max = 80)
        String registrationNumber,

        @Size(max = 80)
        String taxIdentificationNumber,

        @Email
        @Size(max = 150)
        String email,

        @Size(max = 30)
        String phone,

        @Size(max = 200)
        String website,

        @Size(max = 500)
        String address,

        @Size(max = 100)
        String city,

        @Size(max = 100)
        String state,

        @Size(max = 100)
        String country,

        @Size(max = 500)
        String logoUrl
) {
}