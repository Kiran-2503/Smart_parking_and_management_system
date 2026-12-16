package com.smartpark.model;

/**
 * Application user roles matching public.user_role in PostgreSQL.
 */
public enum UserRole {
    CUSTOMER("customer"),
    OWNER("owner"),
    ADMIN("admin");

    private final String dbValue;

    UserRole(String dbValue) {
        this.dbValue = dbValue;
    }

    public String getDbValue() {
        return dbValue;
    }

    public static UserRole fromDbValue(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Role value cannot be null");
        }
        for (UserRole role : values()) {
            if (role.dbValue.equalsIgnoreCase(value.trim())) {
                return role;
            }
        }
        throw new IllegalArgumentException("Unsupported user role: " + value);
    }
}
