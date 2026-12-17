
package com.esms.settings;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SecuritySettingsService {

    private final SecuritySettingsRepository repository;

    public SecuritySettingsService(SecuritySettingsRepository repository) {
        this.repository = repository;
    }

    public SecuritySettingsResponse getSettings() {
        return toResponse(getOrCreateSettings());
    }

    public SecuritySettingsResponse updateSettings(
            SecuritySettingsRequest request) {

        SecuritySettings settings = getOrCreateSettings();

        settings.setMinimumPasswordLength(request.minimumPasswordLength());
        settings.setRequireUppercase(request.requireUppercase());
        settings.setRequireLowercase(request.requireLowercase());
        settings.setRequireNumber(request.requireNumber());
        settings.setRequireSpecialCharacter(
                request.requireSpecialCharacter()
        );

        settings.setMaximumFailedAttempts(
                request.maximumFailedAttempts()
        );

        settings.setLockoutDurationMinutes(
                request.lockoutDurationMinutes()
        );

        settings.setSessionTimeoutSeconds(
                request.sessionTimeoutSeconds()
        );

        return toResponse(repository.save(settings));
    }

    public long getSessionTimeoutSeconds() {
        return getOrCreateSettings().getSessionTimeoutSeconds();
    }

    private SecuritySettings getOrCreateSettings() {
        return repository.findById(1L)
                .orElseGet(() -> repository.save(new SecuritySettings()));
    }

    private SecuritySettingsResponse toResponse(
            SecuritySettings settings) {

        return new SecuritySettingsResponse(
                settings.getMinimumPasswordLength(),
                settings.isRequireUppercase(),
                settings.isRequireLowercase(),
                settings.isRequireNumber(),
                settings.isRequireSpecialCharacter(),
                settings.getMaximumFailedAttempts(),
                settings.getLockoutDurationMinutes(),
                settings.getSessionTimeoutSeconds(),
                settings.getCreatedAt(),
                settings.getUpdatedAt()
        );
    }
}