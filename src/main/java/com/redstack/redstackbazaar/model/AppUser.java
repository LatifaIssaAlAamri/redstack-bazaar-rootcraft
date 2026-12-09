package com.redstack.redstackbazaar.model;

import com.redstack.redstackbazaar.enums.AuthProvider;
import com.redstack.redstackbazaar.enums.Role;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "APP_USER")
public class AppUser {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Enumerated(EnumType.STRING)
    private AuthProvider provider;

    private boolean enabled;

    private LocalDateTime createdAt;

    public AppUser() {

    }

    public AppUser(String fullName, String email,
                   String passwordHash, Role role) {

        this.fullName = fullName;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.provider = AuthProvider.LOCAL;
        this.enabled = true;
        this.createdAt = LocalDateTime.now();
    }

    public UUID getId() {

        return id;
    }

    public String getFullName() {

        return fullName;
    }

    public void setFullName(String fullName) {

        this.fullName = fullName;
    }

    public String getEmail() {

        return email;
    }

    public void setEmail(String email) {

        this.email = email;
    }

    public String getPasswordHash() {

        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {

        this.passwordHash = passwordHash;
    }

    public Role getRole() {

        return role;
    }

    public void setRole(Role role) {

        this.role = role;
    }

    public AuthProvider getProvider() {

        return provider;
    }

    public void setProvider(AuthProvider provider) {

        this.provider = provider;
    }

    public boolean isEnabled() {

        return enabled;
    }

    public void setEnabled(boolean enabled) {

        this.enabled = enabled;
    }

    public LocalDateTime getCreatedAt() {

        return createdAt;
    }
}
