
package com.esms.settings;

import java.time.LocalDateTime;

public record SecuritySettingsResponse(
        int minimumPasswordLength,
        boolean requireUppercase,
        boolean requireLowercase,
        boolean requireNumber,
        boolean requireSpecialCharacter,
        int maximumFailedAttempts,
        int lockoutDurationMinutes,
        int sessionTimeoutSeconds,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}