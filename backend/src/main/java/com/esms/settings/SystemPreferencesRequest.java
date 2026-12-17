package com.esms.settings;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record SystemPreferencesRequest(

        @NotBlank
        @Pattern(regexp = "NGN|USD|GBP|EUR")
        String currency,

        @NotBlank
        @Pattern(regexp = "en")
        String language,

        @NotBlank
        String timeZone,

        @NotBlank
        @Pattern(regexp = "dd/MM/yyyy|MM/dd/yyyy|yyyy-MM-dd")
        String dateFormat,

        @NotNull
        Integer recordsPerPage,

        @NotNull
        Boolean emailNotifications,

        @NotNull
        Boolean inAppNotifications
) {
}
