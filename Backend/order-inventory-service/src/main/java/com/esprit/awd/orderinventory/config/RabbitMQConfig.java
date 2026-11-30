package com.esprit.awd.orderinventory.config;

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

    @Value("${app.rabbitmq.exchange:tijara360.events}")
    private String exchangeName;

    @Value("${app.rabbitmq.queues.product-created:order-inventory.product-created.queue}")
    private String productCreatedQueue;

    @Value("${app.rabbitmq.routing-keys.product-created:store.product.created}")
    private String productCreatedRoutingKey;

    @Bean
    public TopicExchange eventsExchange() {
        return new TopicExchange(exchangeName, true, false);
    }

    @Bean
    public Queue productCreatedQueue() {
        return new Queue(productCreatedQueue, true);
    }

    @Bean
    public Binding productCreatedBinding(Queue productCreatedQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(productCreatedQueue).to(eventsExchange).with(productCreatedRoutingKey);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
