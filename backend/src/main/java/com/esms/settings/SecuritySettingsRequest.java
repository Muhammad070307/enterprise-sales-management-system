
package com.esms.settings;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record SecuritySettingsRequest(

        @Min(value = 8, message = "Minimum password length must be at least 8.")
        @Max(value = 128, message = "Minimum password length cannot exceed 128.")
        int minimumPasswordLength,

        boolean requireUppercase,
        boolean requireLowercase,
        boolean requireNumber,
        boolean requireSpecialCharacter,

        @Min(value = 1, message = "Maximum failed attempts must be at least 1.")
        @Max(value = 20, message = "Maximum failed attempts cannot exceed 20.")
        int maximumFailedAttempts,

        @Min(value = 1, message = "Lockout duration must be at least 1 minute.")
        @Max(value = 1440, message = "Lockout duration cannot exceed 1440 minutes.")
        int lockoutDurationMinutes,

        @Min(value = 60, message = "Session timeout must be at least 60 seconds.")
        @Max(value = 86400, message = "Session timeout cannot exceed 86400 seconds.")
        int sessionTimeoutSeconds
) {}
