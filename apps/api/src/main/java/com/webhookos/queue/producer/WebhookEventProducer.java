package com.webhookos.queue.producer;

import com.webhookos.queue.WebhookQueueConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class WebhookEventProducer {

    private static final Logger log = LoggerFactory.getLogger(WebhookEventProducer.class);
    private final RabbitTemplate rabbitTemplate;

    public WebhookEventProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void sendToQueue(String eventId) {
        log.info("Publicando evento [{}] na Exchange RabbitMQ. Thread ativa: {}", eventId, Thread.currentThread());
        Map<String, String> message = Map.of("eventId", eventId);

        rabbitTemplate.convertAndSend(
                WebhookQueueConfig.EXCHANGE_NAME,
                WebhookQueueConfig.ROUTING_KEY,
                message
        );
    }

    public void sendToRetryQueue(String eventId, long delayInMilliseconds) {
        log.info("Encaminhando evento [{}] para a fila de Retry. Aguardando {}ms", eventId, delayInMilliseconds);
        Map<String, String> message = Map.of("eventId", eventId);

        rabbitTemplate.convertAndSend(
                WebhookQueueConfig.RETRY_EXCHANGE,
                WebhookQueueConfig.RETRY_ROUTING_KEY,
                message,
                new MessagePostProcessor() {
                    @Override
                    public Message postProcessMessage(Message amqpMessage) throws AmqpException {
                        // Injeta o TTL em milissegundos direto no cabeçalho da mensagem individual
                        amqpMessage.getMessageProperties().setExpiration(String.valueOf(delayInMilliseconds));
                        return amqpMessage;
                    }
                }
        );
    }

}