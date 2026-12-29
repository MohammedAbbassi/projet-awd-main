package com.esprit.awd.orderinventory.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
        name = "store-service",
        url = "${app.clients.store.url:}",
        fallback = StoreServiceClientFallback.class
)
public interface StoreServiceClient {

    @GetMapping("/api/v1/products/{productId}")
    StoreProductDto getProductById(@PathVariable("productId") Long productId);
}
