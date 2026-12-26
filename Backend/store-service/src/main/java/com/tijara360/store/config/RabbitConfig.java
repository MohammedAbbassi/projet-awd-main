package com.tijara360.store.config;
import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
@Configuration
public class RabbitConfig {
 public static final String EXCHANGE = "tijara360.events";
 public static final String PRODUCT_CREATED_KEY = "store.product.created";
 @Bean public TopicExchange tijaraEventsExchange(){ return new TopicExchange(EXCHANGE, true, false); }
}
