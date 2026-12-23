package com.esprit.awd.marketing.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String MARKETING_EVENTS_QUEUE = "marketing.events.queue";
    public static final String MARKETING_INBOUND_QUEUE = "marketing.inbound.queue";
    public static final String MARKETING_INBOUND_DLQ = "marketing.inbound.dlq";

    @Value("${marketing.events.exchange:tijara.events}")
    private String exchangeName;

    @Value("${marketing.events.dlx:tijara.events.dlx}")
    private String dlxName;

    @Bean
    public TopicExchange tijaraEventsExchange() {
        return new TopicExchange(exchangeName, true, false);
    }

    @Bean
    public TopicExchange tijaraEventsDlx() {
        return new TopicExchange(dlxName, true, false);
    }

    @Bean
    public Queue marketingEventsQueue() {
        return QueueBuilder.durable(MARKETING_EVENTS_QUEUE).build();
    }

    @Bean
    public Queue marketingInboundQueue() {
        return QueueBuilder.durable(MARKETING_INBOUND_QUEUE)
                .withArgument("x-dead-letter-exchange", dlxName)
                .withArgument("x-dead-letter-routing-key", MARKETING_INBOUND_DLQ)
                .build();
    }

    @Bean
    public Queue marketingInboundDlq() {
        return QueueBuilder.durable(MARKETING_INBOUND_DLQ).build();
    }

    @Bean
    public Binding marketingEventsBinding(Queue marketingEventsQueue, TopicExchange tijaraEventsExchange) {
        return BindingBuilder.bind(marketingEventsQueue).to(tijaraEventsExchange).with("marketing.#");
    }

    @Bean
    public Binding storeDeletedBinding(Queue marketingInboundQueue, TopicExchange tijaraEventsExchange) {
        return BindingBuilder.bind(marketingInboundQueue).to(tijaraEventsExchange).with("store.deleted");
    }

    @Bean
    public Binding userRegisteredBinding(Queue marketingInboundQueue, TopicExchange tijaraEventsExchange) {
        return BindingBuilder.bind(marketingInboundQueue).to(tijaraEventsExchange).with("identity.user.registered");
    }

    @Bean
    public Binding marketingInboundDlqBinding(Queue marketingInboundDlq, TopicExchange tijaraEventsDlx) {
        return BindingBuilder.bind(marketingInboundDlq).to(tijaraEventsDlx).with(MARKETING_INBOUND_DLQ);
    }

    @Bean
    public MessageConverter jacksonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
