package com.smartpark.dto;

import java.util.UUID;

/**
 * Immutable DTO representing the authenticated user's profile and authoritative role.
 */
public final class AuthUserDto {

    private final UUID id;
    private final String role;
    private final String fullName;
    private final String phone;
    private final String avatarUrl;

    public AuthUserDto(UUID id, String role, String fullName, String phone, String avatarUrl) {
        this.id = id;
        this.role = role;
        this.fullName = fullName;
        this.phone = phone;
        this.avatarUrl = avatarUrl;
    }

    public UUID getId() {
        return id;
    }

    public String getRole() {
        return role;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPhone() {
        return phone;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }
}
