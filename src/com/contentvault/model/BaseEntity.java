package com.contentvault.model;

import java.time.LocalDateTime;

/** Parent of every stored record. Holds the identity and dates they all share. */
public abstract class BaseEntity {

    private int id;
    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime updatedAt = createdAt;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    /** Marks the record as changed now. */
    public void touch() {
        updatedAt = LocalDateTime.now();
    }
}
