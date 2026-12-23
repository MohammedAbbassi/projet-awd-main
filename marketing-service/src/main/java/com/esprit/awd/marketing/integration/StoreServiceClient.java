package com.esprit.awd.marketing.integration;

import com.esprit.awd.marketing.config.CorrelationIdFilter;
import com.esprit.awd.marketing.dto.StoreProductSummaryDto;
import com.esprit.awd.marketing.dto.StoreSummaryDto;
import com.esprit.awd.marketing.exception.ResourceNotFoundException;
import com.esprit.awd.marketing.exception.UpstreamServiceException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.net.URI;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Client d'integration synchrone avec store-service (via Eureka/LoadBalancer ou URL directe configuree).
 * Protege par timeouts HTTP, propagation ciblee du jeton Bearer JWT, Retry (GET idempotent) et CircuitBreaker Resilience4j.
 */
@Component
public class StoreServiceClient {

    private static final Logger log = LoggerFactory.getLogger(StoreServiceClient.class);

    private final RestClient restClient;
    private final boolean storeValidationEnabled;
    private final boolean failOpen;
    private final boolean forwardAuthHeader;
    private final boolean trustedAuthTarget;

    @Autowired
    public StoreServiceClient(@Qualifier("loadBalancedRestClientBuilder") RestClient.Builder loadBalancedBuilder,
                              @Qualifier("directRestClientBuilder") RestClient.Builder directBuilder,
                              @Value("${marketing.integrations.store-service.url:http://store-service}") String storeServiceUrl,
                              @Value("${marketing.integrations.store-service.discovery-enabled:true}") boolean discoveryEnabled,
                              @Value("${marketing.store-validation.enabled:false}") boolean storeValidationEnabled,
                              @Value("${marketing.store-validation.fail-open:true}") boolean failOpen,
                              @Value("${marketing.integrations.store-service.forward-auth-header:true}") boolean forwardAuthHeader,
                              @Value("${marketing.integrations.store-service.allowed-auth-hosts:store-service,localhost,127.0.0.1,::1}") String allowedAuthHosts) {
        RestClient.Builder chosenBuilder = discoveryEnabled ? loadBalancedBuilder : directBuilder;
        this.restClient = chosenBuilder.baseUrl(storeServiceUrl).build();
        this.storeValidationEnabled = storeValidationEnabled;
        this.failOpen = failOpen;
        this.forwardAuthHeader = forwardAuthHeader;
        this.trustedAuthTarget = evaluateTrustedTarget(storeServiceUrl, discoveryEnabled, allowedAuthHosts);
    }

    @Retry(name = "storeService")
    @CircuitBreaker(name = "storeService", fallbackMethod = "validateStoreFallback")
    public void validateStoreExistsIfEnabled(Long storeId) {
        if (!storeValidationEnabled || storeId == null) {
            return;
        }
        RestClient.RequestHeadersSpec<?> requestSpec = restClient.get().uri("/stores/{id}", storeId);
        propagateAuthorizationIfPresent(requestSpec);
        requestSpec.retrieve()
                .onStatus(status -> status.value() == 404, (req, res) -> {
                    throw new ResourceNotFoundException("Boutique (store-service) introuvable : storeId=" + storeId);
                })
                .onStatus(HttpStatusCode::isError, (req, res) -> {
                    throw new UpstreamServiceException(
                            "store-service a repondu avec le statut HTTP " + res.getStatusCode() + " pour storeId=" + storeId);
                })
                .toBodilessEntity();
    }

    @Retry(name = "storeService")
    @CircuitBreaker(name = "storeService", fallbackMethod = "getStoreSummaryFallback")
    public Optional<StoreSummaryDto> getStoreSummary(Long storeId) {
        if (!storeValidationEnabled || storeId == null) {
            return Optional.empty();
        }
        RestClient.RequestHeadersSpec<?> requestSpec = restClient.get().uri("/stores/{id}", storeId);
        propagateAuthorizationIfPresent(requestSpec);
        StoreSummaryDto store = requestSpec.retrieve()
                .onStatus(status -> status.value() == 404, (req, res) -> {
                    throw new ResourceNotFoundException("Boutique (store-service) introuvable : storeId=" + storeId);
                })
                .onStatus(HttpStatusCode::isError, (req, res) -> {
                    throw new UpstreamServiceException(
                            "store-service a repondu avec le statut HTTP " + res.getStatusCode() + " pour storeId=" + storeId);
                })
                .body(StoreSummaryDto.class);
        return Optional.ofNullable(store);
    }

    @Retry(name = "storeService")
    @CircuitBreaker(name = "storeService", fallbackMethod = "getStoreProductsFallback")
    public List<StoreProductSummaryDto> getStoreProducts(Long storeId, int page, int size) {
        if (!storeValidationEnabled || storeId == null) {
            return Collections.emptyList();
        }
        RestClient.RequestHeadersSpec<?> requestSpec = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/stores/{storeId}/products")
                        .queryParam("page", Math.max(0, page))
                        .queryParam("size", Math.min(Math.max(1, size), 100))
                        .build(storeId));
        propagateAuthorizationIfPresent(requestSpec);
        StoreProductPage payload = requestSpec.retrieve()
                .onStatus(status -> status.value() == 404, (req, res) -> {
                    throw new ResourceNotFoundException("Boutique (store-service) introuvable : storeId=" + storeId);
                })
                .onStatus(HttpStatusCode::isError, (req, res) -> {
                    throw new UpstreamServiceException(
                            "store-service a repondu avec le statut HTTP " + res.getStatusCode() + " pour storeId=" + storeId);
                })
                .body(StoreProductPage.class);
        return payload != null && payload.content() != null ? payload.content() : Collections.emptyList();
    }

    @SuppressWarnings("unused")
    private void validateStoreFallback(Long storeId, Throwable ex) {
        if (ex instanceof ResourceNotFoundException notFound) {
            throw notFound;
        }
        log.warn("store-service indisponible (CircuitBreaker/Retry fallback) lors de la validation storeId={} : {}",
                storeId, ex.getMessage());
        if (!failOpen) {
            throw new UpstreamServiceException(
                    "Impossible de verifier la boutique " + storeId + " aupres de store-service", ex);
        }
    }

    @SuppressWarnings("unused")
    private Optional<StoreSummaryDto> getStoreSummaryFallback(Long storeId, Throwable ex) {
        if (ex instanceof ResourceNotFoundException notFound) {
            throw notFound;
        }
        log.warn("Fallback getStoreSummary pour storeId={} : {}", storeId, ex.getMessage());
        if (!failOpen) {
            throw new UpstreamServiceException(
                    "Impossible de recuperer la boutique " + storeId + " depuis store-service", ex);
        }
        return Optional.empty();
    }

    @SuppressWarnings("unused")
    private List<StoreProductSummaryDto> getStoreProductsFallback(Long storeId, int page, int size, Throwable ex) {
        if (ex instanceof ResourceNotFoundException notFound) {
            throw notFound;
        }
        log.warn("Fallback getStoreProducts pour storeId={} : {}", storeId, ex.getMessage());
        if (!failOpen) {
            throw new UpstreamServiceException(
                    "Impossible de recuperer le catalogue de la boutique " + storeId, ex);
        }
        return Collections.emptyList();
    }

    private void propagateAuthorizationIfPresent(RestClient.RequestHeadersSpec<?> requestSpec) {
        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        if (correlationId != null && !correlationId.isBlank()) {
            requestSpec.header(CorrelationIdFilter.CORRELATION_ID_HEADER, correlationId);
        }
        if (!forwardAuthHeader || !trustedAuthTarget) {
            return;
        }
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes servletAttrs) {
            HttpServletRequest currentRequest = servletAttrs.getRequest();
            String auth = currentRequest.getHeader(HttpHeaders.AUTHORIZATION);
            if (auth != null && auth.trim().regionMatches(true, 0, "Bearer ", 0, 7)) {
                requestSpec.header(HttpHeaders.AUTHORIZATION, auth.trim());
            }
        }
    }

    private boolean evaluateTrustedTarget(String storeServiceUrl, boolean discoveryEnabled, String allowedAuthHosts) {
        try {
            URI uri = URI.create(storeServiceUrl);
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if ("https".equalsIgnoreCase(scheme)) {
                return true;
            }
            if (host == null || host.isBlank()) {
                return false;
            }
            Set<String> allowed = Arrays.stream(allowedAuthHosts.split(","))
                    .map(h -> h.trim().toLowerCase(Locale.ROOT))
                    .filter(h -> !h.isBlank())
                    .collect(Collectors.toSet());
            boolean hostAllowed = allowed.contains(host.toLowerCase(Locale.ROOT))
                    || (discoveryEnabled && "store-service".equalsIgnoreCase(host));
            if (!hostAllowed) {
                log.warn("Propagation Authorization desactivee vers une cible store-service non approuvee : {}", storeServiceUrl);
            }
            return hostAllowed;
        } catch (IllegalArgumentException ex) {
            log.warn("URL store-service invalide pour l'evaluation de confiance : {}", storeServiceUrl);
            return false;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record StoreProductPage(List<StoreProductSummaryDto> content) {}
}
