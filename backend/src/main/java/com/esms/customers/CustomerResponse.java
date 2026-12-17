package com.esms.customers;

import java.time.LocalDateTime;

public record CustomerResponse(
        Long id,
        String fullName,
        String companyName,
        String email,
        String phone,
        String address,
        String notes,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}