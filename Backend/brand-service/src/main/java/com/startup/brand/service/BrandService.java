package com.startup.brand.service;

import com.startup.brand.dto.BrandIdentityKitDto;
import com.startup.brand.dto.CreateAssetRequest;
import com.startup.brand.dto.CreateBrandRequest;
import com.startup.brand.entity.Brand;
import com.startup.brand.entity.BrandAsset;
import com.startup.brand.repository.BrandAssetRepository;
import com.startup.brand.repository.BrandRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional
public class BrandService {

    private final BrandRepository brandRepository;
    private final BrandAssetRepository assetRepository;

    public BrandService(BrandRepository brandRepository, BrandAssetRepository assetRepository) {
        this.brandRepository = brandRepository;
        this.assetRepository = assetRepository;
    }

    public List<Brand> findAll(Long projectId, String ownerEmail) {
        if (projectId != null) {
            return brandRepository.findByProjectId(projectId);
        }
        if (ownerEmail != null && !ownerEmail.isBlank()) {
            return brandRepository.findByOwnerEmail(ownerEmail);
        }
        return brandRepository.findAll();
    }

    public Optional<Brand> findById(Long id) {
        return brandRepository.findById(id);
    }

    public Brand createBrand(CreateBrandRequest req) {
        Brand brand = new Brand(req.projectId(), req.name(), req.slogan(), req.description(), req.ownerEmail());
        if (req.primaryColor() != null) brand.setPrimaryColor(req.primaryColor());
        if (req.secondaryColor() != null) brand.setSecondaryColor(req.secondaryColor());
        if (req.accentColor() != null) brand.setAccentColor(req.accentColor());
        if (req.backgroundColor() != null) brand.setBackgroundColor(req.backgroundColor());
        if (req.fontHeading() != null) brand.setFontHeading(req.fontHeading());
        if (req.fontBody() != null) brand.setFontBody(req.fontBody());
        if (req.logoUrl() != null) brand.setLogoUrl(req.logoUrl());
        if (req.brandVoice() != null) brand.setBrandVoice(req.brandVoice());
        return brandRepository.save(brand);
    }

    public Optional<Brand> updateBrand(Long id, CreateBrandRequest req) {
        return brandRepository.findById(id).map(brand -> {
            if (req.name() != null) brand.setName(req.name());
            if (req.slogan() != null) brand.setSlogan(req.slogan());
            if (req.description() != null) brand.setDescription(req.description());
            if (req.primaryColor() != null) brand.setPrimaryColor(req.primaryColor());
            if (req.secondaryColor() != null) brand.setSecondaryColor(req.secondaryColor());
            if (req.accentColor() != null) brand.setAccentColor(req.accentColor());
            if (req.backgroundColor() != null) brand.setBackgroundColor(req.backgroundColor());
            if (req.fontHeading() != null) brand.setFontHeading(req.fontHeading());
            if (req.fontBody() != null) brand.setFontBody(req.fontBody());
            if (req.logoUrl() != null) brand.setLogoUrl(req.logoUrl());
            if (req.brandVoice() != null) brand.setBrandVoice(req.brandVoice());
            return brandRepository.save(brand);
        });
    }

    public boolean deleteBrand(Long id) {
        if (brandRepository.existsById(id)) {
            brandRepository.deleteById(id);
            return true;
        }
        return false;
    }

    public Optional<BrandAsset> addAsset(Long brandId, CreateAssetRequest req) {
        return brandRepository.findById(brandId).map(brand -> {
            BrandAsset asset = new BrandAsset(
                    brand,
                    req.assetName(),
                    req.assetType(),
                    req.fileUrl(),
                    req.fileSize(),
                    req.mimeType()
            );
            return assetRepository.save(asset);
        });
    }

    public List<BrandAsset> getAssets(Long brandId) {
        return assetRepository.findByBrandId(brandId);
    }

    public boolean deleteAsset(Long assetId) {
        if (assetRepository.existsById(assetId)) {
            assetRepository.deleteById(assetId);
            return true;
        }
        return false;
    }

    public Optional<BrandIdentityKitDto> getIdentityKit(Long brandId) {
        return brandRepository.findById(brandId).map(brand -> {
            Map<String, String> palette = Map.of(
                    "primary", brand.getPrimaryColor(),
                    "secondary", brand.getSecondaryColor(),
                    "accent", brand.getAccentColor(),
                    "background", brand.getBackgroundColor()
            );
            Map<String, String> typo = Map.of(
                    "heading", brand.getFontHeading(),
                    "body", brand.getFontBody()
            );
            List<BrandAsset> assets = assetRepository.findByBrandId(brandId);
            return new BrandIdentityKitDto(
                    brand.getId(),
                    brand.getName(),
                    brand.getSlogan(),
                    brand.getBrandVoice(),
                    palette,
                    typo,
                    assets
            );
        });
    }
}
