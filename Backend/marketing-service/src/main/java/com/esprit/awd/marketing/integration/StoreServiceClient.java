package com.esprit.awd.marketing.integration;

import com.esprit.awd.marketing.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Client d'integration synchrone avec store-service via Eureka/LoadBalancer.
 * Desactive par defaut en execution autonome (marketing.store-validation.enabled=false).
 */
@Component
public class StoreServiceClient {

    private static final Logger log = LoggerFactory.getLogger(StoreServiceClient.class);

    private final RestClient restClient;

    @Value("${marketing.store-validation.enabled:false}")
    private boolean storeValidationEnabled;

    public StoreServiceClient(RestClient.Builder loadBalancedRestClientBuilder) {
        this.restClient = loadBalancedRestClientBuilder.baseUrl("http://store-service").build();
    }

    public void validateStoreExistsIfEnabled(Long storeId) {
        if (!storeValidationEnabled || storeId == null) {
            return;
        }
        try {
            restClient.get()
                    .uri("/stores/{id}", storeId)
                    .retrieve()
                    .onStatus(status -> status.value() == 404, (req, res) -> {
                        throw new ResourceNotFoundException("Boutique (store-service) introuvable : storeId=" + storeId);
                    })
                    .onStatus(HttpStatusCode::isError, (req, res) -> {
                        log.warn("Reponse HTTP {} lors de la verification storeId={}", res.getStatusCode(), storeId);
                    })
                    .toBodilessEntity();
        } catch (ResourceNotFoundException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("store-service injoignable lors de la verification storeId={} : {}", storeId, ex.getMessage());
        }
    }
}
