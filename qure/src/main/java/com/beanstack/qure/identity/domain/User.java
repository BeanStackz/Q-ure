package com.beanstack.qure.identity.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity 
@Table (name = "users")
public class User {

    @Id 
    @GeneratedValue (strategy = jakarta.persistence.GenerationType.UUID)
    private UUID id;

    @Column (nullable = false, unique = true, length = 255)
    private String email;

    @Column (name = "password_hash", nullable = false)
    private String passwordHash;

    @Column (nullable = false, length = 30)
    @Enumerated (jakarta.persistence.EnumType.STRING)
    private Role role;

    @Column (name = "is_active", nullable = false)
    private boolean active = true;

    @Column (name = "email_verified", nullable = false)
    private boolean emailVerified = false;

    @Column (name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column (name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "must_change_password", nullable = false)
    private boolean mustChangePassword = false;

    @PrePersist 
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate 
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    protected User() {}

    public User(String email, String passwordHash, Role role) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    public User(
            String email,
            String passwordHash,
            Role role,
            boolean mustChangePassword
    ) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.mustChangePassword = mustChangePassword;
    }

    public UUID getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public void verifyEmail() {
        this.emailVerified = true;
    }
    
    public void markEmailVerified() {
        this.emailVerified = true;
    }

    public void deactivate() {
        this.active = false;
    }

    public void activate() {
        this.active = true;
    }

    public boolean mustChangePassword() {
        return mustChangePassword;
    }

    public void changePassword(String newPasswordHash) {
        this.passwordHash = newPasswordHash;
        this.mustChangePassword = false;
    }

    public void requirePasswordChange() {
        this.mustChangePassword = true;
    }
        
}
