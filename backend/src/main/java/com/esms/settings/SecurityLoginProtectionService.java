
package com.esms.settings;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;

@Service
public class SecurityLoginProtectionService {

    private final SecurityLoginAttemptRepository attemptRepository;
    private final SecurityAuditLogRepository auditRepository;
    private final SecuritySettingsService settingsService;

    public SecurityLoginProtectionService(
            SecurityLoginAttemptRepository attemptRepository,
            SecurityAuditLogRepository auditRepository,
            SecuritySettingsService settingsService) {
        this.attemptRepository = attemptRepository;
        this.auditRepository = auditRepository;
        this.settingsService = settingsService;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean isLocked(String email) {
        String normalizedEmail = normalizeEmail(email);

        Optional<SecurityLoginAttempt> optional =
                attemptRepository.findByEmailIgnoreCase(normalizedEmail);

        if (optional.isEmpty()) {
            return false;
        }

        SecurityLoginAttempt attempt = optional.get();
        LocalDateTime now = LocalDateTime.now();

        if (attempt.getLockedUntil() == null) {
            return false;
        }

        if (attempt.getLockedUntil().isAfter(now)) {
            return true;
        }

        attempt.setFailedAttempts(0);
        attempt.setLockedUntil(null);
        attemptRepository.save(attempt);

        return false;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(String email, String ipAddress) {
        String normalizedEmail = normalizeEmail(email);
        LocalDateTime now = LocalDateTime.now();

        SecurityLoginAttempt attempt = attemptRepository
                .findByEmailIgnoreCase(normalizedEmail)
                .orElseGet(() -> {
                    SecurityLoginAttempt created =
                            new SecurityLoginAttempt();
                    created.setEmail(normalizedEmail);
                    return created;
                });

        if (attempt.getLockedUntil() != null
                && attempt.getLockedUntil().isAfter(now)) {
            saveAudit(
                    "LOGIN_LOCKED",
                    normalizedEmail,
                    ipAddress,
                    "Login attempt rejected while the account identifier is locked."
            );
            return;
        }

        if (attempt.getLockedUntil() != null
                && !attempt.getLockedUntil().isAfter(now)) {
            attempt.setFailedAttempts(0);
            attempt.setLockedUntil(null);
        }

        attempt.setFailedAttempts(attempt.getFailedAttempts() + 1);
        attempt.setLastAttemptAt(now);

        SecuritySettingsResponse settings =
                settingsService.getSettings();

        boolean lockoutStarted =
                attempt.getFailedAttempts()
                        >= settings.maximumFailedAttempts();

        if (lockoutStarted) {
            attempt.setLockedUntil(
                    now.plusMinutes(settings.lockoutDurationMinutes())
            );
        }

        attemptRepository.save(attempt);

        if (lockoutStarted) {
            saveAudit(
                    "LOGIN_LOCKED",
                    normalizedEmail,
                    ipAddress,
                    "Login temporarily locked after reaching the configured failed-attempt limit."
            );
        } else {
            saveAudit(
                    "LOGIN_FAILURE",
                    normalizedEmail,
                    ipAddress,
                    "Invalid login credentials. Failed attempt "
                            + attempt.getFailedAttempts() + "."
            );
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordSuccess(String email, String ipAddress) {
        String normalizedEmail = normalizeEmail(email);

        attemptRepository.findByEmailIgnoreCase(normalizedEmail)
                .ifPresent(attempt -> {
                    attempt.setFailedAttempts(0);
                    attempt.setLockedUntil(null);
                    attempt.setLastAttemptAt(LocalDateTime.now());
                    attemptRepository.save(attempt);
                });

        saveAudit(
                "LOGIN_SUCCESS",
                normalizedEmail,
                ipAddress,
                "User logged in successfully."
        );
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordLockedAttempt(String email, String ipAddress) {
        saveAudit(
                "LOGIN_LOCKED",
                normalizeEmail(email),
                ipAddress,
                "Login attempt rejected while the account identifier is locked."
        );
    }

    private void saveAudit(
            String eventType,
            String email,
            String ipAddress,
            String description) {

        SecurityAuditLog log = new SecurityAuditLog();
        log.setEventType(eventType);
        log.setEmail(email);
        log.setIpAddress(ipAddress);
        log.setDescription(description);

        auditRepository.save(log);
    }

    private String normalizeEmail(String email) {
        return email == null
                ? ""
                : email.trim().toLowerCase(Locale.ROOT);
    }
}