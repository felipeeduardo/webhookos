package com.webhookos.queue;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class WebhookQueueConfig {

    public static final String EXCHANGE_NAME = "webhookos.v1.events";
    public static final String QUEUE_NAME = "webhookos.v1.events.ingested";
    public static final String ROUTING_KEY = "webhook.event.ingested";
    public static final String RETRY_EXCHANGE = "webhookos.v1.events.retry";
    public static final String RETRY_QUEUE = "webhookos.v1.events.waiting";
    public static final String RETRY_ROUTING_KEY = "webhook.event.retry";

    @Bean
    public TopicExchange webhookExchange() {
        return new TopicExchange(EXCHANGE_NAME);
    }

    @Bean
    public Queue webhookQueue() {
        // Queue durável para garantir que as mensagens não sumam se o RabbitMQ reiniciar
        return new Queue(QUEUE_NAME, true);
    }

    @Bean
    public Binding webhookBinding(Queue webhookQueue, TopicExchange webhookExchange) {
        return BindingBuilder.bind(webhookQueue).to(webhookExchange).with(ROUTING_KEY);
    }

    @Bean
    public TopicExchange retryExchange() {
        return new TopicExchange(RETRY_EXCHANGE);
    }

    @Bean
    public Queue retryQueue() {
        // Esta fila agirá como um buffer de espera dinâmico
        return QueueBuilder.durable(RETRY_QUEUE)
                // Quando a mensagem expirar aqui (TTL acabar), manda de volta para a exchange principal
                .withArgument("x-dead-letter-exchange", EXCHANGE_NAME)
                // E com a routing key de consumo original
                .withArgument("x-dead-letter-routing-key", ROUTING_KEY)
                .build();
    }

    @Bean
    public Binding retryBinding(Queue retryQueue, TopicExchange retryExchange) {
        return BindingBuilder.bind(retryQueue).to(retryExchange).with(RETRY_ROUTING_KEY);
    }

    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}