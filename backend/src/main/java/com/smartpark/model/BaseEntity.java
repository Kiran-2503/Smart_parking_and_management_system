package com.smartpark.model;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Abstract base class for SmartPark domain entities.
 * Demonstrates OOP encapsulation and inheritance for shared identity and audit fields.
 */
public abstract class BaseEntity {

    private UUID id;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    protected BaseEntity() {
    }

    protected BaseEntity(UUID id, OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        this.id = id;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(OffsetDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
