package com.esms.auth;

import java.util.List;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        UserSummary user
) {
    public record UserSummary(
            Long id,
            String fullName,
            String email,
            List<String> roles,
            List<String> permissions
    ) {}
}