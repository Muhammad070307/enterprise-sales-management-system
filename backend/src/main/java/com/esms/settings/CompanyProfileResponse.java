
package com.esms.settings;

import java.time.LocalDateTime;

public record CompanyProfileResponse(
        Long id,
        String companyName,
        String legalName,
        String registrationNumber,
        String taxIdentificationNumber,
        String email,
        String phone,
        String website,
        String address,
        String city,
        String state,
        String country,
        String logoUrl,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}