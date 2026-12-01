package com.esprit.awd.gateway.filter;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.URI;

/**
 * Exposes the matched Gateway route and LoadBalancer-selected downstream instance
 * in response headers for every proxied microservice call.
 */
@Component
public class LoadBalancerHeaderFilter implements GlobalFilter, Ordered {

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        exchange.getResponse().beforeCommit(() -> {
            HttpHeaders headers = exchange.getResponse().getHeaders();
            Route route = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);
            if (route != null) {
                headers.set("X-LoadBalancer-Route", route.getId());
            }
            URI targetUri = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_REQUEST_URL_ATTR);
            if (targetUri != null && targetUri.getHost() != null && !"lb".equalsIgnoreCase(targetUri.getScheme())) {
                String instance = targetUri.getPort() > 0
                        ? targetUri.getHost() + ":" + targetUri.getPort()
                        : targetUri.getHost();
                headers.set("X-LoadBalancer-Instance", instance);
            }
            return Mono.empty();
        });
        return chain.filter(exchange);
    }
}
