package com.startup.brand.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateBrandRequest(
        Long projectId,
        @NotBlank(message = "Brand name is required") String name,
        String slogan,
        String description,
        String ownerEmail,
        String primaryColor,
        String secondaryColor,
        String accentColor,
        String backgroundColor,
        String fontHeading,
        String fontBody,
        String logoUrl,
        String brandVoice
) {}
