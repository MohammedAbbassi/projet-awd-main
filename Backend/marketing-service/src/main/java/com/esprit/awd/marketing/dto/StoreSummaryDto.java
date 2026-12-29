package com.esprit.awd.marketing.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Contrat DTO synchrone recu depuis store-service (GET /stores/{id}).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record StoreSummaryDto(
        Long id,
        String name,
        String description,
        String imageUrl
) {}
