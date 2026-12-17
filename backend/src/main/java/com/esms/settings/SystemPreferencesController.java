package com.esms.settings;

import com.esms.common.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/settings/preferences")
public class SystemPreferencesController {

    private final SystemPreferencesService service;

    public SystemPreferencesController(SystemPreferencesService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<SystemPreferencesResponse> getPreferences() {
        return ApiResponse.success(
                "System preferences retrieved successfully.",
                service.getPreferences()
        );
    }

    @PutMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ApiResponse<SystemPreferencesResponse> updatePreferences(
            @Valid @RequestBody SystemPreferencesRequest request) {

        return ApiResponse.success(
                "System preferences updated successfully.",
                service.updatePreferences(request)
        );
    }
}
