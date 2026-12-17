
package com.esms.settings;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CompanyProfileService {

    private static final Long PROFILE_ID = 1L;

    private final CompanyProfileRepository repository;

    public CompanyProfileService(CompanyProfileRepository repository) {
        this.repository = repository;
    }

    public CompanyProfileResponse getProfile() {
        return toResponse(getOrCreateProfile());
    }

    public CompanyProfileResponse updateProfile(
            CompanyProfileRequest request) {

        CompanyProfile profile = getOrCreateProfile();

        profile.setCompanyName(clean(request.companyName()));
        profile.setLegalName(clean(request.legalName()));
        profile.setRegistrationNumber(clean(request.registrationNumber()));
        profile.setTaxIdentificationNumber(
                clean(request.taxIdentificationNumber())
        );
        profile.setEmail(clean(request.email()));
        profile.setPhone(clean(request.phone()));
        profile.setWebsite(clean(request.website()));
        profile.setAddress(clean(request.address()));
        profile.setCity(clean(request.city()));
        profile.setState(clean(request.state()));
        profile.setCountry(clean(request.country()));
        profile.setLogoUrl(clean(request.logoUrl()));

        return toResponse(repository.save(profile));
    }

    private CompanyProfile getOrCreateProfile() {
        return repository.findById(PROFILE_ID)
                .orElseGet(() -> repository.save(new CompanyProfile()));
    }

    private String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private CompanyProfileResponse toResponse(CompanyProfile profile) {
        return new CompanyProfileResponse(
                profile.getId(),
                profile.getCompanyName(),
                profile.getLegalName(),
                profile.getRegistrationNumber(),
                profile.getTaxIdentificationNumber(),
                profile.getEmail(),
                profile.getPhone(),
                profile.getWebsite(),
                profile.getAddress(),
                profile.getCity(),
                profile.getState(),
                profile.getCountry(),
                profile.getLogoUrl(),
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }
}