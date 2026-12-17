package com.esms.reports;

import com.esms.common.response.ApiResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportsController {

    private final ReportsService reportsService;

    public ReportsController(ReportsService reportsService) {
        this.reportsService = reportsService;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAuthority('reports.view')")
    public ApiResponse<ReportsOverviewResponse> getOverview() {
        return ApiResponse.success(
                "Business overview report retrieved successfully.",
                reportsService.getOverview()
        );
    }
}
