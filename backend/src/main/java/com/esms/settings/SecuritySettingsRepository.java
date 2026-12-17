package com.esms.settings;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SecuritySettingsRepository
        extends JpaRepository<SecuritySettings, Long> {
}