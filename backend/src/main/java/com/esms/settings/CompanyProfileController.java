
package com.esms.settings;

import com.esms.common.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/settings/company-profile")
public class CompanyProfileController {

    private final CompanyProfileService service;

    public CompanyProfileController(CompanyProfileService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<CompanyProfileResponse> getProfile() {
        return ApiResponse.success(
                "Company profile retrieved successfully.",
                service.getProfile()
        );
    }

    @PutMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ApiResponse<CompanyProfileResponse> updateProfile(
            @Valid @RequestBody CompanyProfileRequest request) {

        return ApiResponse.success(
                "Company profile updated successfully.",
                service.updateProfile(request)
        );
    }
}