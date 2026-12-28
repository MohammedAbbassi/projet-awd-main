package com.esprit.awd.gateway.filter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.reactivestreams.Publisher;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.filter.NettyWriteResponseFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Rewrites OpenAPI "servers" on proxied /v3/api-docs/* responses so Swagger UI
 * sends "Try it out" requests through the API Gateway instead of directly to
 * downstream service hosts/ports (avoiding CORS and unreachable internal IPs).
 */
@Component
public class OpenApiServerRewriteFilter implements GlobalFilter, Ordered {

    private final ObjectMapper objectMapper;

    public OpenApiServerRewriteFilter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public int getOrder() {
        return NettyWriteResponseFilter.WRITE_RESPONSE_FILTER_ORDER - 1;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        if (path == null || !path.startsWith("/v3/api-docs")) {
            return chain.filter(exchange);
        }

        // Request plain JSON from downstream so the response body is never gzipped.
        ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                .headers(headers -> headers.remove(HttpHeaders.ACCEPT_ENCODING))
                .build();

        ServerHttpResponse originalResponse = exchange.getResponse();
        ServerHttpResponseDecorator decoratedResponse = new ServerHttpResponseDecorator(originalResponse) {
            @Override
            public Mono<Void> writeWith(Publisher<? extends DataBuffer> body) {
                if (getStatusCode() == null || !getStatusCode().is2xxSuccessful()) {
                    return super.writeWith(body);
                }
                MediaType contentType = getHeaders().getContentType();
                if (contentType == null || !MediaType.APPLICATION_JSON.isCompatibleWith(contentType)) {
                    return super.writeWith(body);
                }

                return DataBufferUtils.join(Flux.from(body)).flatMap(dataBuffer -> {
                    byte[] rawBytes = new byte[dataBuffer.readableByteCount()];
                    try {
                        dataBuffer.read(rawBytes);
                    } finally {
                        DataBufferUtils.release(dataBuffer);
                    }

                    byte[] rewritten = rewriteServers(rawBytes);
                    getHeaders().remove(HttpHeaders.CONTENT_ENCODING);
                    getHeaders().remove(HttpHeaders.TRANSFER_ENCODING);
                    getHeaders().setContentLength(rewritten.length);

                    DataBuffer outBuffer = bufferFactory().wrap(rewritten);
                    return super.writeWith(Mono.just(outBuffer));
                });
            }

            @Override
            public Mono<Void> writeAndFlushWith(Publisher<? extends Publisher<? extends DataBuffer>> body) {
                return writeWith(Flux.from(body).flatMapSequential(p -> p));
            }
        };

        return chain.filter(exchange.mutate().request(mutatedRequest).response(decoratedResponse).build());
    }

    private byte[] rewriteServers(byte[] rawBytes) {
        try {
            JsonNode root = objectMapper.readTree(rawBytes);
            if (root instanceof ObjectNode objectNode) {
                ArrayNode servers = objectMapper.createArrayNode();
                ObjectNode gatewayServer = objectMapper.createObjectNode();
                gatewayServer.put("url", "/");
                gatewayServer.put("description", "API Gateway");
                servers.add(gatewayServer);
                objectNode.set("servers", servers);
                return objectMapper.writeValueAsBytes(objectNode);
            }
        } catch (Exception ignored) {
            // Fall back to original payload if downstream did not return an OpenAPI object.
        }
        return rawBytes;
    }
}
