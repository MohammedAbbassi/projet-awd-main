package com.esprit.awd.marketing.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Entite UML SocialAccount : compte reseau social connecte (aucun secret OAuth stocke en clair).
 */
@Entity
@Table(name = "channels")
public class SocialAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long storeId;

    @Column(nullable = false)
    private String ownerEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SocialPlatform platform;

    @Column(nullable = false)
    private String accountName;

    private String accountHandle;

    @Column(nullable = false)
    private Boolean connected = true;

    private LocalDateTime connectedAt;

    private LocalDateTime disconnectedAt;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @JsonIgnore
    @OneToMany(mappedBy = "socialAccount")
    private List<ScheduledPublication> publications = new ArrayList<>();

    public SocialAccount() {}

    public void connectAccount() {
        this.connected = true;
        this.connectedAt = LocalDateTime.now();
        this.disconnectedAt = null;
    }

    public void disconnectAccount() {
        this.connected = false;
        this.disconnectedAt = LocalDateTime.now();
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.ownerEmail != null) {
            this.ownerEmail = this.ownerEmail.trim().toLowerCase(Locale.ROOT);
        }
        if (this.connected == null) {
            this.connected = true;
        }
        if (Boolean.TRUE.equals(this.connected) && this.connectedAt == null) {
            this.connectedAt = now;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
        if (this.ownerEmail != null) {
            this.ownerEmail = this.ownerEmail.trim().toLowerCase(Locale.ROOT);
        }
    }

    public Long getId() { return id; }
    public Long getStoreId() { return storeId; }
    public void setStoreId(Long storeId) { this.storeId = storeId; }
    public String getOwnerEmail() { return ownerEmail; }
    public void setOwnerEmail(String ownerEmail) { this.ownerEmail = ownerEmail; }
    public SocialPlatform getPlatform() { return platform; }
    public void setPlatform(SocialPlatform platform) { this.platform = platform; }
    public String getAccountName() { return accountName; }
    public void setAccountName(String accountName) { this.accountName = accountName; }
    public String getAccountHandle() { return accountHandle; }
    public void setAccountHandle(String accountHandle) { this.accountHandle = accountHandle; }
    public Boolean getConnected() { return connected; }
    public void setConnected(Boolean connected) { this.connected = connected; }
    public LocalDateTime getConnectedAt() { return connectedAt; }
    public LocalDateTime getDisconnectedAt() { return disconnectedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public List<ScheduledPublication> getPublications() { return publications; }
}
