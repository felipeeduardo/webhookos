package com.webhookos.queue.consumer;

import com.webhookos.core.domain.WebhookSignerService;
import com.webhookos.database.entity.EndpointEntity;
import com.webhookos.database.entity.WebhookDeliveryLogEntity;
import com.webhookos.database.entity.WebhookEventEntity;
import com.webhookos.database.repository.EndpointRepository;
import com.webhookos.database.repository.WebhookDeliveryLogRepository;
import com.webhookos.database.repository.WebhookEventRepository;
import com.webhookos.queue.WebhookQueueConfig;
import com.webhookos.queue.producer.WebhookEventProducer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Component
public class WebhookEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(WebhookEventConsumer.class);
    private static final int MAX_ATTEMPTS = 5;

    private final WebhookEventRepository eventRepository;
    private final EndpointRepository endpointRepository;
    private final WebhookDeliveryLogRepository deliveryLogRepository;
    private final WebhookSignerService signerService;
    private final WebhookRestClient restClient;
    private final WebhookEventProducer eventProducer;

    public WebhookEventConsumer(WebhookEventRepository eventRepository,
                                EndpointRepository endpointRepository,
                                WebhookDeliveryLogRepository deliveryLogRepository,
                                WebhookSignerService signerService,
                                WebhookRestClient restClient,
                                WebhookEventProducer eventProducer) {
        this.eventRepository = eventRepository;
        this.endpointRepository = endpointRepository;
        this.deliveryLogRepository = deliveryLogRepository;
        this.signerService = signerService;
        this.restClient = restClient;
        this.eventProducer = eventProducer;
    }

    @RabbitListener(queues = WebhookQueueConfig.QUEUE_NAME)
    public void consumeMessage(Map<String, String> message) {
        String eventId = message.get("eventId");
        log.info("🚀 [Worker] Processando Evento ID: {}", eventId);

        WebhookEventEntity event = eventRepository.findById(eventId).orElse(null);
        if (event == null) {
            log.error("Evento ID {} não encontrado no banco.", eventId);
            return;
        }

        if ("SUCCESS".equals(event.getCurrentStatus()) || event.getCurrentAttempt() >= MAX_ATTEMPTS) {
            log.info("Evento {} já processado ou finalizado com status: {}", eventId, event.getCurrentStatus());
            return;
        }

        EndpointEntity endpoint = endpointRepository.findById(event.getEndpointId()).orElse(null);
        if (endpoint == null) {
            log.error("❌ Endpoint ID {} associado ao evento não foi localizado no banco. Abortando disparo.", event.getEndpointId());
            return;
        }

        String targetUrl = endpoint.getUrl();          // URL real cadastrada (ex: vinda da migration ou painel)
        String secretKey = endpoint.getSecretKey();    // Chave secreta real para criptografia
        String signature = signerService.generateSignature(event.getPayload(), secretKey);

        long startTime = System.currentTimeMillis();
        int httpStatus = restClient.sendWebhook(targetUrl, event.getPayload(), signature);
        long endTime = System.currentTimeMillis();
        long latencyMs = endTime - startTime;

        int currentAttempt = event.getCurrentAttempt() + 1;
        event.setCurrentAttempt(currentAttempt);

        WebhookDeliveryLogEntity deliveryLog = new WebhookDeliveryLogEntity();
        deliveryLog.setId(UUID.randomUUID().toString());
        deliveryLog.setEventId(event.getId());
        deliveryLog.setAttempt(currentAttempt);
        deliveryLog.setResponseStatus(httpStatus);
        deliveryLog.setLatencyMs(latencyMs);
        deliveryLog.setCreatedAt(LocalDateTime.now());

        if (httpStatus >= 200 && httpStatus < 300) {
            event.setCurrentStatus("SUCCESS");
            deliveryLog.setResponseBody("OK - Webhook processado pelo destino");
            log.info("✅ Webhook entregue com sucesso na tentativa {}!", currentAttempt);

            eventRepository.save(event);
        } else {
            deliveryLog.setErrorMessage("Servidor de destino retornou erro HTTP " + httpStatus);

            if (currentAttempt < MAX_ATTEMPTS) {
                event.setCurrentStatus("RETRYING");

                // Cálculo de Exponential Backoff: 10s, 30s, 90s, 270s...
                long delayInSeconds = 10 * (long) Math.pow(3, currentAttempt - 1);
                long delayInMilliseconds = delayInSeconds * 1000;

                event.setNextAttemptAt(LocalDateTime.now().plusSeconds(delayInSeconds));
                eventRepository.save(event);

                log.warn("❌ Falha no disparo (Status {}). Agendando tentativa {}/{} para daqui a {} segundos.",
                        httpStatus, currentAttempt + 1, MAX_ATTEMPTS, delayInSeconds);

                eventProducer.sendToRetryQueue(eventId, delayInMilliseconds);
            } else {
                event.setCurrentStatus("FAILED");
                log.error("🚨 Limite máximo de {} tentativas atingido para o evento {}. Desistindo.", MAX_ATTEMPTS, eventId);
            }
        }
        eventRepository.save(event);
        deliveryLogRepository.save(deliveryLog);
    }
}