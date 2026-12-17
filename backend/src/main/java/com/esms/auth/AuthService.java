
package com.esms.auth;

import com.esms.security.EsmsUserDetails;
import com.esms.security.JwtService;
import com.esms.settings.SecurityLoginProtectionService;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final SecurityLoginProtectionService loginProtection;

    public AuthService(
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            SecurityLoginProtectionService loginProtection) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.loginProtection = loginProtection;
    }

    public AuthResponse login(LoginRequest request, String ipAddress) {

        String email = request.email().trim();

        if (loginProtection.isLocked(email)) {
            loginProtection.recordLockedAttempt(email, ipAddress);
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid email or password."
            );
        }

        Authentication authentication;

        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            email,
                            request.password()
                    )
            );
        } catch (AuthenticationException exception) {
            loginProtection.recordFailure(email, ipAddress);

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid email or password."
            );
        }

        EsmsUserDetails user =
                (EsmsUserDetails) authentication.getPrincipal();

        String token = jwtService.generateToken(user);

        loginProtection.recordSuccess(email, ipAddress);

        return new AuthResponse(
                token,
                "Bearer",
                jwtService.getExpirationSeconds(),
                new AuthResponse.UserSummary(
                        user.getId(),
                        user.getFullName(),
                        user.getUsername(),
                        user.getRoleCodes(),
                        user.getPermissionCodes()
                )
        );
    }
}