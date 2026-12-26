package com.startup.builder.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMqConfiguration {
    public static final String EXCHANGE = "startup.domain.events";
    public static final String PROJECT_EVENTS_QUEUE = "startup.project.events";

    @Bean
    TopicExchange startupDomainEventsExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    Queue startupProjectEventsQueue() {
        return new Queue(PROJECT_EVENTS_QUEUE, true);
    }

    @Bean
    Binding startupProjectEventsBinding(Queue startupProjectEventsQueue,
                                        TopicExchange startupDomainEventsExchange) {
        return BindingBuilder.bind(startupProjectEventsQueue)
                .to(startupDomainEventsExchange).with("startup.project.#");
    }

    @Bean
    MessageConverter rabbitMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
