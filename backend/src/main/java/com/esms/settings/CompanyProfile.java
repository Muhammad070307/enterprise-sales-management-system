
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
@Table(name = "company_profile")
public class CompanyProfile {

    @Id
    private Long id = 1L;

    @Column(nullable = false, length = 150)
    private String companyName = "";

    @Column(length = 150)
    private String legalName = "";

    @Column(length = 80)
    private String registrationNumber = "";

    @Column(length = 80)
    private String taxIdentificationNumber = "";

    @Column(length = 150)
    private String email = "";

    @Column(length = 30)
    private String phone = "";

    @Column(length = 200)
    private String website = "";

    @Column(length = 500)
    private String address = "";

    @Column(length = 100)
    private String city = "";

    @Column(length = 100)
    private String state = "";

    @Column(length = 100)
    private String country = "Nigeria";

    @Column(length = 500)
    private String logoUrl = "";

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