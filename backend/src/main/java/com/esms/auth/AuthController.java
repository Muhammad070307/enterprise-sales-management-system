
package com.esms.auth;

import com.esms.common.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(
            @jakarta.validation.Valid
            @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {

        return ApiResponse.success(
                "Login successful.",
                authService.login(
                        request,
                        httpRequest.getRemoteAddr()
                )
        );
    }

    @GetMapping("/me")
    public ApiResponse<AuthResponse.UserSummary> currentUser(
            @AuthenticationPrincipal Jwt jwt) {

        List<String> roles =
                jwt.getClaimAsStringList("roles");

        List<String> permissions =
                jwt.getClaimAsStringList("permissions");

        AuthResponse.UserSummary summary =
                new AuthResponse.UserSummary(
                        Long.valueOf(jwt.getSubject()),
                        jwt.getClaimAsString("fullName"),
                        jwt.getClaimAsString("email"),
                        roles != null ? roles : Collections.emptyList(),
                        permissions != null
                                ? permissions
                                : Collections.emptyList()
                );

        return ApiResponse.success(
                "Authenticated user.",
                summary
        );
    }
}