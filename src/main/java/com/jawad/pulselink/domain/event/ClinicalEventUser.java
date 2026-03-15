package com.jawad.pulselink.domain.event;

import jakarta.persistence.*;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "pulselink_users")
public class ClinicalEventUser {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(unique = true, nullable = false, length = 50)
    private String username;

    @Column(nullable = false)
    private String passwordHash;

    @Column(unique = true, nullable = false, length = 120)
    private String email;

    @Column(length = 100)
    private String displayName;

    @ElementCollection(fetch = FetchType.EAGER)
    @Enumerated(EnumType.STRING)
    private Set<ClinicalRole> roles;

    private boolean active = true;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public Set<ClinicalRole> getRoles() { return roles; }
    public void setRoles(Set<ClinicalRole> roles) { this.roles = roles; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    // Builder
    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private final ClinicalEventUser u = new ClinicalEventUser();
        public Builder username(String v)        { u.username = v; return this; }
        public Builder passwordHash(String v)    { u.passwordHash = v; return this; }
        public Builder email(String v)           { u.email = v; return this; }
        public Builder displayName(String v)     { u.displayName = v; return this; }
        public Builder roles(Set<ClinicalRole> v){ u.roles = v; return this; }
        public Builder active(boolean v)         { u.active = v; return this; }
        public ClinicalEventUser build()         { return u; }
    }
}
