package com.tijara360.analytics.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ topology for asynchronous ingestion of business events emitted by
 * peer microservices (OrderCreated, UserRegistered, PostPublished).
 *
 * A single topic exchange carries per-domain routing keys; the Analytics Service
 * binds its own durable queues so consumers remain decoupled from producers.
 */
@Configuration
public class RabbitConfig {

    public static final String TOPIC_EXCHANGE = "tijara360.events";

    public static final String QUEUE_ORDER_CREATED = "analytics.order-created";
    public static final String QUEUE_USER_REGISTERED = "analytics.user-registered";
    public static final String QUEUE_POST_PUBLISHED = "analytics.post-published";

    public static final String RK_ORDER_CREATED = "order.created";
    public static final String RK_USER_REGISTERED = "user.registered";
    public static final String RK_POST_PUBLISHED = "post.published";

    @Bean
    public TopicExchange analyticsEventsExchange() {
        return ExchangeBuilder.topicExchange(TOPIC_EXCHANGE).durable(true).build();
    }

    @Bean
    public Queue orderCreatedQueue() {
        return QueueBuilder.durable(QUEUE_ORDER_CREATED).build();
    }

    @Bean
    public Queue userRegisteredQueue() {
        return QueueBuilder.durable(QUEUE_USER_REGISTERED).build();
    }

    @Bean
    public Queue postPublishedQueue() {
        return QueueBuilder.durable(QUEUE_POST_PUBLISHED).build();
    }

    @Bean
    public Binding orderCreatedBinding(Queue orderCreatedQueue, TopicExchange analyticsEventsExchange) {
        return BindingBuilder.bind(orderCreatedQueue).to(analyticsEventsExchange).with(RK_ORDER_CREATED);
    }

    @Bean
    public Binding userRegisteredBinding(Queue userRegisteredQueue, TopicExchange analyticsEventsExchange) {
        return BindingBuilder.bind(userRegisteredQueue).to(analyticsEventsExchange).with(RK_USER_REGISTERED);
    }

    @Bean
    public Binding postPublishedBinding(Queue postPublishedQueue, TopicExchange analyticsEventsExchange) {
        return BindingBuilder.bind(postPublishedQueue).to(analyticsEventsExchange).with(RK_POST_PUBLISHED);
    }

    /** JSON payload deserialization for @RabbitListener methods. */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory, MessageConverter jsonMessageConverter) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(jsonMessageConverter);
        factory.setDefaultRequeueRejected(false);
        return factory;
    }
}
