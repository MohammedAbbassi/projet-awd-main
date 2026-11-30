package com.startup.brand.dto;

import com.startup.brand.entity.AssetType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateAssetRequest(
        @NotBlank(message = "Asset name is required") String assetName,
        @NotNull(message = "Asset type is required") AssetType assetType,
        @NotBlank(message = "File URL is required") String fileUrl,
        Long fileSize,
        String mimeType
) {}
