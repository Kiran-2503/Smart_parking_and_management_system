package com.smartpark.service;

import com.smartpark.dto.AuthUserDto;
import com.smartpark.model.Profile;
import com.smartpark.repository.ProfileRepository;

import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

/**
 * Service for loading authoritative user profiles and role information.
 */
public class AuthService {

    private final ProfileRepository profileRepository;

    public AuthService() {
        this(new ProfileRepository());
    }

    public AuthService(ProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    public Optional<Profile> getProfileById(UUID userId) throws SQLException {
        return profileRepository.findById(userId);
    }

    public AuthUserDto toDto(Profile profile) {
        return new AuthUserDto(
                profile.getId(),
                profile.getRole().getDbValue(),
                profile.getFullName(),
                profile.getPhone(),
                profile.getAvatarUrl()
        );
    }
}
