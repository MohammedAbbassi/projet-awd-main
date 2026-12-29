package com.esprit.awd.orderinventory.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    @Value("${app.rabbitmq.exchange:tijara360.events}")
    private String exchangeName;

    @Value("${app.rabbitmq.dlx:tijara360.events.dlx}")
    private String deadLetterExchangeName;

    @Value("${app.rabbitmq.queues.product-created:order-inventory.product-created.queue}")
    private String productCreatedQueue;

    @Value("${app.rabbitmq.queues.product-created-dlq:order-inventory.product-created.dlq}")
    private String productCreatedDlq;

    @Value("${app.rabbitmq.routing-keys.product-created:store.product.created}")
    private String productCreatedRoutingKey;

    @Value("${app.rabbitmq.routing-keys.product-created-dlq:store.product.created.dlq}")
    private String productCreatedDlqRoutingKey;

    @Bean
    public TopicExchange eventsExchange() {
        return new TopicExchange(exchangeName, true, false);
    }

    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(deadLetterExchangeName, true, false);
    }

    @Bean
    public Queue productCreatedQueue() {
        return QueueBuilder.durable(productCreatedQueue)
                .withArgument("x-dead-letter-exchange", deadLetterExchangeName)
                .withArgument("x-dead-letter-routing-key", productCreatedDlqRoutingKey)
                .build();
    }

    @Bean
    public Queue productCreatedDlq() {
        return QueueBuilder.durable(productCreatedDlq).build();
    }

    @Bean
    public Binding productCreatedBinding(Queue productCreatedQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(productCreatedQueue).to(eventsExchange).with(productCreatedRoutingKey);
    }

    @Bean
    public Binding productCreatedDlqBinding(Queue productCreatedDlq, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(productCreatedDlq).to(deadLetterExchange).with(productCreatedDlqRoutingKey);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
