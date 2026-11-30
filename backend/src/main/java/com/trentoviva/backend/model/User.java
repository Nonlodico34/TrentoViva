package com.trentoviva.backend.model;

import java.util.LinkedHashSet;
import java.util.Set;

public class User {
    private Long id;
    private String email;
    private String passwordHash;
    private String oauthProvider;
    private String oauthId;
    private UserRole role;
    private Set<UserRole> roles = new LinkedHashSet<>();
    private String fullName;
    private String phone;
    private String bio;
    private String avatarUrl;
    private String taxCodeOrVat;
    private boolean isDeleted;
    private String createdAt;
    private String updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getOauthProvider() { return oauthProvider; }
    public void setOauthProvider(String oauthProvider) { this.oauthProvider = oauthProvider; }
    public String getOauthId() { return oauthId; }
    public void setOauthId(String oauthId) { this.oauthId = oauthId; }

    public UserRole getRole() { return role; }
    public void setRole(UserRole role) {
        this.role = role;
        if (role != null) {
            this.roles.add(role);
        }
    }

    public Set<UserRole> getRoles() {
        if (roles.isEmpty() && role != null) {
            roles.add(role);
        }
        return roles;
    }

    public void setRoles(Set<UserRole> roles) {
        this.roles = (roles != null) ? new LinkedHashSet<>(roles) : new LinkedHashSet<>();
        if (this.role != null) {
            this.roles.add(this.role);
        }
    }

    public boolean hasRole(UserRole target) {
        return getRoles().contains(target);
    }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }
    public String getTaxCodeOrVat() { return taxCodeOrVat; }
    public void setTaxCodeOrVat(String taxCodeOrVat) { this.taxCodeOrVat = taxCodeOrVat; }
    public boolean isDeleted() { return isDeleted; }
    public void setDeleted(boolean deleted) { isDeleted = deleted; }
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
}