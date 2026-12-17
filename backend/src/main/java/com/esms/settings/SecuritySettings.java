
package com.esms.settings;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "security_settings")
@Getter
@Setter
@NoArgsConstructor
public class SecuritySettings {

    @Id
    private Long id = 1L;

    // Password policy
    @Column(nullable = false)
    private int minimumPasswordLength = 8;

    @Column(nullable = false)
    private boolean requireUppercase = true;

    @Column(nullable = false)
    private boolean requireLowercase = true;

    @Column(nullable = false)
    private boolean requireNumber = true;

    @Column(nullable = false)
    private boolean requireSpecialCharacter = true;

    // Login protection
    @Column(nullable = false)
    private int maximumFailedAttempts = 5;

    @Column(nullable = false)
    private int lockoutDurationMinutes = 15;

    // Session management
    @Column(nullable = false)
    private int sessionTimeoutSeconds = 900;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
