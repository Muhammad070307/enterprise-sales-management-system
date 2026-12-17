package com.esms.settings;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SecurityAuditLogRepository
        extends JpaRepository<SecurityAuditLog, Long> {
}