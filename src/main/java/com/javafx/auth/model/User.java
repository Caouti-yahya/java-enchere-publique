package com.javafx.auth.model;

import java.time.LocalDateTime;

/**
 * Modèle représentant un utilisateur dans l'application
 */
public class User {
    public enum Role {
        USER, MODERATOR, ADMIN
    }
    
    private Integer id;
    private String name;
    private String email;
    private String password; // Stocké en hash BCrypt
    private LocalDateTime createdAt;
    
    // Modération
    private Role role = Role.USER;
    private boolean isSuspended = false;
    private String suspensionReason;
    private LocalDateTime suspendedAt;
    private Integer suspendedBy;
    private LocalDateTime banExpiresAt;

    // Constructeur par défaut
    public User() {
    }

    // Constructeur avec paramètres
    public User(String name, String email, String password) {
        this.name = name;
        this.email = email;
        this.password = password;
    }

    // Constructeur complet
    public User(Integer id, String name, String email, String password, LocalDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.password = password;
        this.createdAt = createdAt;
    }

    // Getters et Setters
    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    // Getters et Setters pour la modération
    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role != null ? role : Role.USER;
    }

    public boolean isSuspended() {
        return isSuspended;
    }

    public void setSuspended(boolean suspended) {
        this.isSuspended = suspended;
    }

    public String getSuspensionReason() {
        return suspensionReason;
    }

    public void setSuspensionReason(String suspensionReason) {
        this.suspensionReason = suspensionReason;
    }

    public LocalDateTime getSuspendedAt() {
        return suspendedAt;
    }

    public void setSuspendedAt(LocalDateTime suspendedAt) {
        this.suspendedAt = suspendedAt;
    }

    public Integer getSuspendedBy() {
        return suspendedBy;
    }

    public void setSuspendedBy(Integer suspendedBy) {
        this.suspendedBy = suspendedBy;
    }

    public LocalDateTime getBanExpiresAt() {
        return banExpiresAt;
    }

    public void setBanExpiresAt(LocalDateTime banExpiresAt) {
        this.banExpiresAt = banExpiresAt;
    }
    
    // Méthodes utilitaires
    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
    
    public boolean isModerator() {
        return role == Role.MODERATOR || role == Role.ADMIN;
    }
    
    public boolean canModerate() {
        return isModerator() && !isSuspended;
    }
    
    /**
     * Vérifie si l'utilisateur est actuellement banni (suspension ou ban temporaire actif)
     */
    public boolean isBanned() {
        if (isSuspended) {
            return true;
        }
        if (banExpiresAt != null) {
            return java.time.LocalDateTime.now().isBefore(banExpiresAt);
        }
        return false;
    }

    @Override
    public String toString() {
        return "User{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", email='" + email + '\'' +
                ", role=" + role +
                ", isSuspended=" + isSuspended +
                ", createdAt=" + createdAt +
                '}';
    }
}



