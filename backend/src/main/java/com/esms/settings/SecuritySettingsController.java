
package com.esms.settings;

import com.esms.common.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/settings/security")
public class SecuritySettingsController {

    private final SecuritySettingsService securitySettingsService;

    public SecuritySettingsController(
            SecuritySettingsService securitySettingsService) {
        this.securitySettingsService = securitySettingsService;
    }

    @GetMapping
    public ApiResponse<SecuritySettingsResponse> getSettings() {

        return ApiResponse.success(
                "Security settings retrieved successfully.",
                securitySettingsService.getSettings()
        );
    }

    @PutMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ApiResponse<SecuritySettingsResponse> updateSettings(
            @Valid @RequestBody SecuritySettingsRequest request) {

        return ApiResponse.success(
                "Security settings updated successfully.",
                securitySettingsService.updateSettings(request)
        );
    }
}