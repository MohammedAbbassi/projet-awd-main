package com.startup.brand.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "brands")
public class Brand {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long projectId;

    @NotBlank(message = "Brand name is required")
    @Column(nullable = false)
    private String name;

    private String slogan;

    @Column(length = 1000)
    private String description;

    private String ownerEmail;

    // Palette de couleurs de marque (HEX)
    private String primaryColor = "#1D3557";
    private String secondaryColor = "#457B9D";
    private String accentColor = "#E63946";
    private String backgroundColor = "#F1FAEE";

    // Typographie
    private String fontHeading = "Poppins";
    private String fontBody = "Inter";

    private String logoUrl;

    private String brandVoice = "Professionnel, Moderne, Accessible";

    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime updatedAt = LocalDateTime.now();

    @OneToMany(mappedBy = "brand", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<BrandAsset> assets = new ArrayList<>();

    public Brand() {}

    public Brand(Long projectId, String name, String slogan, String description, String ownerEmail) {
        this.projectId = projectId;
        this.name = name;
        this.slogan = slogan;
        this.description = description;
        this.ownerEmail = ownerEmail;
    }

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSlogan() { return slogan; }
    public void setSlogan(String slogan) { this.slogan = slogan; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getOwnerEmail() { return ownerEmail; }
    public void setOwnerEmail(String ownerEmail) { this.ownerEmail = ownerEmail; }

    public String getPrimaryColor() { return primaryColor; }
    public void setPrimaryColor(String primaryColor) { this.primaryColor = primaryColor; }

    public String getSecondaryColor() { return secondaryColor; }
    public void setSecondaryColor(String secondaryColor) { this.secondaryColor = secondaryColor; }

    public String getAccentColor() { return accentColor; }
    public void setAccentColor(String accentColor) { this.accentColor = accentColor; }

    public String getBackgroundColor() { return backgroundColor; }
    public void setBackgroundColor(String backgroundColor) { this.backgroundColor = backgroundColor; }

    public String getFontHeading() { return fontHeading; }
    public void setFontHeading(String fontHeading) { this.fontHeading = fontHeading; }

    public String getFontBody() { return fontBody; }
    public void setFontBody(String fontBody) { this.fontBody = fontBody; }

    public String getLogoUrl() { return logoUrl; }
    public void setLogoUrl(String logoUrl) { this.logoUrl = logoUrl; }

    public String getBrandVoice() { return brandVoice; }
    public void setBrandVoice(String brandVoice) { this.brandVoice = brandVoice; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public List<BrandAsset> getAssets() { return assets; }
    public void setAssets(List<BrandAsset> assets) { this.assets = assets; }
}
