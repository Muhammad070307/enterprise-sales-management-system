package com.esms.settings;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.List;

@Service
@Transactional
public class SystemPreferencesService {

    private static final Long PREFERENCES_ID = 1L;

    private final SystemPreferencesRepository repository;

    public SystemPreferencesService(SystemPreferencesRepository repository) {
        this.repository = repository;
    }

    public SystemPreferencesResponse getPreferences() {
        SystemPreferences preferences = repository.findById(PREFERENCES_ID)
                .orElseGet(() -> repository.save(createDefaults()));

        return toResponse(preferences);
    }

    public SystemPreferencesResponse updatePreferences(
            SystemPreferencesRequest request) {

        validateRequest(request);

        SystemPreferences preferences = repository.findById(PREFERENCES_ID)
                .orElseGet(this::createDefaults);

        preferences.setCurrency(request.currency());
        preferences.setLanguage(request.language());
        preferences.setTimeZone(request.timeZone());
        preferences.setDateFormat(request.dateFormat());
        preferences.setRecordsPerPage(request.recordsPerPage());
        preferences.setEmailNotifications(request.emailNotifications());
        preferences.setInAppNotifications(request.inAppNotifications());

        return toResponse(repository.save(preferences));
    }

    private void validateRequest(SystemPreferencesRequest request) {

        if (!List.of(10, 20, 50, 100).contains(request.recordsPerPage())) {
            throw new IllegalArgumentException(
                    "Records per page must be 10, 20, 50 or 100."
            );
        }

        try {
            ZoneId.of(request.timeZone());
        } catch (DateTimeException exception) {
            throw new IllegalArgumentException(
                    "Please provide a valid time zone."
            );
        }
    }

    private SystemPreferences createDefaults() {
        return new SystemPreferences();
    }

    private SystemPreferencesResponse toResponse(
            SystemPreferences preferences) {

        return new SystemPreferencesResponse(
                preferences.getId(),
                preferences.getCurrency(),
                preferences.getLanguage(),
                preferences.getTimeZone(),
                preferences.getDateFormat(),
                preferences.getRecordsPerPage(),
                preferences.isEmailNotifications(),
                preferences.isInAppNotifications(),
                preferences.getCreatedAt(),
                preferences.getUpdatedAt()
        );
    }
}
