
package com.esms.settings;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "security_audit_logs",
    indexes = {
        @Index(
            name = "idx_security_audit_time",
            columnList = "occurred_at"
        ),
        @Index(
            name = "idx_security_audit_email",
            columnList = "email"
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
public class SecurityAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String eventType;

    @Column(length = 150)
    private String email;

    @Column(length = 100)
    private String ipAddress;

    @Column(length = 500)
    private String description;

    @Column(name = "occurred_at", nullable = false)
    private LocalDateTime occurredAt;

    @PrePersist
    protected void onCreate() {
        occurredAt = LocalDateTime.now();
    }
}
