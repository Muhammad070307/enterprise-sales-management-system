package com.esms.security;

import com.esms.settings.SecuritySettingsService;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class JwtService {

    private final JwtEncoder jwtEncoder;
    private final SecuritySettingsService securitySettingsService;

    public JwtService(
            JwtEncoder jwtEncoder,
            SecuritySettingsService securitySettingsService) {
        this.jwtEncoder = jwtEncoder;
        this.securitySettingsService = securitySettingsService;
    }

    public String generateToken(EsmsUserDetails user) {
        Instant now = Instant.now();
        long expirationSeconds = getExpirationSeconds();

        List<String> roles = user.getRoleCodes();
        List<String> permissions = user.getPermissionCodes();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("esms-api")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(expirationSeconds))
                .subject(user.getId().toString())
                .claim("email", user.getUsername())
                .claim("fullName", user.getFullName())
                .claim("roles", roles)
                .claim("permissions", permissions)
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

        return jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }

    public long getExpirationSeconds() {
        return securitySettingsService.getSessionTimeoutSeconds();
    }
}
