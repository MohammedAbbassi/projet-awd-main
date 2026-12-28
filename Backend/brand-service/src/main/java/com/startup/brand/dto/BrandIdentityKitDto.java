package com.startup.brand.dto;

import com.startup.brand.entity.BrandAsset;
import java.util.List;
import java.util.Map;

public record BrandIdentityKitDto(
        Long brandId,
        String brandName,
        String slogan,
        String brandVoice,
        Map<String, String> colorPalette,
        Map<String, String> typography,
        List<BrandAsset> assets
) {}
