package com.esprit.awd.orderinventory.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class StoreServiceClientFallback implements StoreServiceClient {

    private static final Logger log = LoggerFactory.getLogger(StoreServiceClientFallback.class);

    @Override
    public StoreProductDto getProductById(Long productId) {
        log.warn("store-service indisponible lors de la verification du produit {} (fallback active)", productId);
        return null;
    }
}
