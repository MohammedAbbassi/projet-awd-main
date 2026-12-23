package com.esprit.awd.marketing.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class HttpClientConfig {

    @Value("${marketing.integrations.store-service.connect-timeout-ms:2000}")
    private int connectTimeoutMs;

    @Value("${marketing.integrations.store-service.read-timeout-ms:3000}")
    private int readTimeoutMs;

    @Bean
    @Primary
    @Qualifier("directRestClientBuilder")
    public RestClient.Builder directRestClientBuilder() {
        return RestClient.builder().requestFactory(createRequestFactory());
    }

    @Bean
    @LoadBalanced
    @Qualifier("loadBalancedRestClientBuilder")
    public RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder().requestFactory(createRequestFactory());
    }

    private SimpleClientHttpRequestFactory createRequestFactory() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeoutMs);
        factory.setReadTimeout(readTimeoutMs);
        return factory;
    }
}
