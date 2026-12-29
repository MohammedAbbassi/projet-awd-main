package com.esprit.awd.marketing.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

/**
 * Contrat DTO synchrone pour les produits d'une boutique (GET /stores/{storeId}/products).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record StoreProductSummaryDto(
        Long id,
        String name,
        String description,
        BigDecimal price,
        String imageUrl
) {}
