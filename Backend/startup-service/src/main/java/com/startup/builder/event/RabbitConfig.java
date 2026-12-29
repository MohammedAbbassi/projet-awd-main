package com.startup.builder.event;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Declares the shared topic exchange so ProjectCreated events are never sent
 * to a non-existent exchange, regardless of which service starts first.
 */
@Configuration
public class RabbitConfig {

    @Bean
    public TopicExchange startupEventsExchange(
            @Value("${app.rabbitmq.exchange:tijara360.events}") String exchange) {
        return new TopicExchange(exchange, true, false);
    }
}
