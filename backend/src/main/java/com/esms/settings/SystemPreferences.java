package com.esms.settings;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "system_preferences")
public class SystemPreferences {

    @Id
    private Long id = 1L;

    @Column(nullable = false, length = 3)
    private String currency = "NGN";

    @Column(nullable = false, length = 10)
    private String language = "en";

    @Column(nullable = false, length = 60)
    private String timeZone = "Africa/Lagos";

    @Column(nullable = false, length = 20)
    private String dateFormat = "dd/MM/yyyy";

    @Column(nullable = false)
    private Integer recordsPerPage = 10;

    @Column(nullable = false)
    private boolean emailNotifications = true;

    @Column(nullable = false)
    private boolean inAppNotifications = true;

    @Column(nullable = false, updatable = false)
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
