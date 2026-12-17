package com.esms.settings;

import java.time.LocalDateTime;

public record SystemPreferencesResponse(
        Long id,
        String currency,
        String language,
        String timeZone,
        String dateFormat,
        Integer recordsPerPage,
        boolean emailNotifications,
        boolean inAppNotifications,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
