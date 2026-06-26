package com.webhookos.core.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQMailConfig {

    public static final String MAIL_QUEUE = "mail.notification.queue";
    public static final String EXCHANGE_NAME = "webhookos.exchange";
    public static final String ROUTING_KEY = "mail.notification.routing";

    @Bean
    public Queue mailQueue() {
        return new Queue(MAIL_QUEUE, true); // Fila durável
    }

    @Bean
    public DirectExchange webhookosExchange() {
        return new DirectExchange(EXCHANGE_NAME, true, false);
    }

    @Bean
    public Binding mailBinding(Queue mailQueue, DirectExchange webhookosExchange) {
        return BindingBuilder.bind(mailQueue).to(webhookosExchange).with(ROUTING_KEY);
    }
}