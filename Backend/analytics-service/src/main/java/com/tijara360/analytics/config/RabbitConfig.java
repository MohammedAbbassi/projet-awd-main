package com.tijara360.analytics.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ topology for asynchronous ingestion of business events (SOP-104).
 *
 * <p>Every subscription owns a durable queue named after the SOP contract.
 * Queues are bound to the platform topic exchange {@code tijara360.events}
 * and to the exchanges already used by peer services ({@code tijara.events}
 * for Order/Marketing, {@code startup.domain.events} for Startup Builder) so
 * events are received regardless of which routing-key prefix the producer uses.
 * Topic patterns ({@code #.order.created}) match both {@code order.created}
 * and prefixed keys such as {@code identity.user.registered}.</p>
 */
@Configuration
public class RabbitConfig {

    public static final String TOPIC_EXCHANGE = "tijara360.events";
    public static final String PEER_EXCHANGE = "tijara.events";
    public static final String STARTUP_EXCHANGE = "startup.domain.events";

    public static final String QUEUE_USER_REGISTERED = "analytics.user.registered.queue";
    public static final String QUEUE_PROJECT_CREATED = "analytics.project.created.queue";
    public static final String QUEUE_ORDER_CREATED = "analytics.order.created.queue";
    public static final String QUEUE_POST_PUBLISHED = "analytics.post.published.queue";

    public static final String RK_USER_REGISTERED_PATTERN = "#.user.registered";
    public static final String RK_PROJECT_CREATED_PATTERN = "#.project.created";
    public static final String RK_ORDER_CREATED_PATTERN = "#.order.created";
    public static final String RK_POST_PUBLISHED_PATTERN = "#.post.published";

    @Bean
    public TopicExchange analyticsEventsExchange() {
        return ExchangeBuilder.topicExchange(TOPIC_EXCHANGE).durable(true).build();
    }

    @Bean
    public TopicExchange peerEventsExchange() {
        return ExchangeBuilder.topicExchange(PEER_EXCHANGE).durable(true).build();
    }

    @Bean
    public TopicExchange startupEventsExchange() {
        return ExchangeBuilder.topicExchange(STARTUP_EXCHANGE).durable(true).build();
    }

    @Bean
    public Queue userRegisteredQueue() {
        return QueueBuilder.durable(QUEUE_USER_REGISTERED).build();
    }

    @Bean
    public Queue projectCreatedQueue() {
        return QueueBuilder.durable(QUEUE_PROJECT_CREATED).build();
    }

    @Bean
    public Queue orderCreatedQueue() {
        return QueueBuilder.durable(QUEUE_ORDER_CREATED).build();
    }

    @Bean
    public Queue postPublishedQueue() {
        return QueueBuilder.durable(QUEUE_POST_PUBLISHED).build();
    }

    // --- Main platform exchange bindings -------------------------------------

    @Bean
    public Binding userRegisteredBinding(Queue userRegisteredQueue, TopicExchange analyticsEventsExchange) {
        return BindingBuilder.bind(userRegisteredQueue).to(analyticsEventsExchange).with(RK_USER_REGISTERED_PATTERN);
    }

    @Bean
    public Binding projectCreatedBinding(Queue projectCreatedQueue, TopicExchange analyticsEventsExchange) {
        return BindingBuilder.bind(projectCreatedQueue).to(analyticsEventsExchange).with(RK_PROJECT_CREATED_PATTERN);
    }

    @Bean
    public Binding orderCreatedBinding(Queue orderCreatedQueue, TopicExchange analyticsEventsExchange) {
        return BindingBuilder.bind(orderCreatedQueue).to(analyticsEventsExchange).with(RK_ORDER_CREATED_PATTERN);
    }

    @Bean
    public Binding postPublishedBinding(Queue postPublishedQueue, TopicExchange analyticsEventsExchange) {
        return BindingBuilder.bind(postPublishedQueue).to(analyticsEventsExchange).with(RK_POST_PUBLISHED_PATTERN);
    }

    // --- Peer exchange bindings (teammate producers) -------------------------

    @Bean
    public Binding userRegisteredPeerBinding(Queue userRegisteredQueue, TopicExchange peerEventsExchange) {
        return BindingBuilder.bind(userRegisteredQueue).to(peerEventsExchange).with(RK_USER_REGISTERED_PATTERN);
    }

    @Bean
    public Binding postPublishedPeerBinding(Queue postPublishedQueue, TopicExchange peerEventsExchange) {
        return BindingBuilder.bind(postPublishedQueue).to(peerEventsExchange).with(RK_POST_PUBLISHED_PATTERN);
    }

    @Bean
    public Binding orderCreatedPeerBinding(Queue orderCreatedQueue, TopicExchange peerEventsExchange) {
        return BindingBuilder.bind(orderCreatedQueue).to(peerEventsExchange).with(RK_ORDER_CREATED_PATTERN);
    }

    @Bean
    public Binding projectCreatedStartupBinding(Queue projectCreatedQueue, TopicExchange startupEventsExchange) {
        return BindingBuilder.bind(projectCreatedQueue).to(startupEventsExchange).with(RK_PROJECT_CREATED_PATTERN);
    }

    /**
     * JSON payload deserialization for @RabbitListener methods. Spring Boot's
     * auto-configured listener container factory picks this converter up and
     * still honours the {@code spring.rabbitmq.listener.simple.*} properties.
     */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
