package com.smartpark.model;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Domain model representing a row in public.profiles.
 * Passwords are never stored here; authentication is handled by Supabase Auth.
 */
public class Profile extends BaseEntity {

    private UserRole role;
    private String fullName;
    private String phone;
    private String avatarUrl;

    public Profile() {
    }

    public Profile(UUID id, UserRole role, String fullName, String phone, String avatarUrl,
                   OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        super(id, createdAt, updatedAt);
        this.role = role;
        this.fullName = fullName;
        this.phone = phone;
        this.avatarUrl = avatarUrl;
    }

    public UserRole getRole() {
        return role;
    }

    public void setRole(UserRole role) {
        this.role = role;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }
}
