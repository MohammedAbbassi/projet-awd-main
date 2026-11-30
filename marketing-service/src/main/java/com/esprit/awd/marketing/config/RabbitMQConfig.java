package com.esprit.awd.marketing.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String MARKETING_EVENTS_QUEUE = "marketing.events.queue";

    @Value("${marketing.events.exchange:tijara.events}")
    private String exchangeName;

    @Bean
    public TopicExchange tijaraEventsExchange() {
        return new TopicExchange(exchangeName, true, false);
    }

    @Bean
    public Queue marketingEventsQueue() {
        return new Queue(MARKETING_EVENTS_QUEUE, true);
    }

    @Bean
    public Binding marketingEventsBinding(Queue marketingEventsQueue, TopicExchange tijaraEventsExchange) {
        return BindingBuilder.bind(marketingEventsQueue).to(tijaraEventsExchange).with("marketing.#");
    }

    @Bean
    public MessageConverter jacksonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
