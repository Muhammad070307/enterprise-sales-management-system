package com.esms.settings;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SystemPreferencesRepository
        extends JpaRepository<SystemPreferences, Long> {
}
