package com.webhookos.endpoint.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.webhookos.core.exception.UnauthorizedException;
import com.webhookos.database.entity.AccountEntity;
import com.webhookos.database.entity.EndpointEntity;
import com.webhookos.database.entity.WebhookDeliveryLogEntity;
import com.webhookos.database.repository.AccountRepository;
import com.webhookos.database.repository.EndpointRepository;
import com.webhookos.database.repository.WebhookDeliveryLogRepository;
import com.webhookos.endpoint.dto.CreateEndpointRequest;
import com.webhookos.endpoint.dto.DeliveryLogResponse;
import com.webhookos.endpoint.dto.EndpointResponse;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class EndpointService {

    private final AccountRepository accountRepository;
    private final EndpointRepository endpointRepository;
    private final WebhookDeliveryLogRepository deliveryLogRepository;
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    public EndpointService(AccountRepository accountRepository,
                           EndpointRepository endpointRepository,
                           WebhookDeliveryLogRepository deliveryLogRepository,
                           RabbitTemplate rabbitTemplate,
                           ObjectMapper objectMapper) {
        this.accountRepository = accountRepository;
        this.endpointRepository = endpointRepository;
        this.deliveryLogRepository = deliveryLogRepository;
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
    }

    // Validador auxiliar de API Key para reutilizarmos
    private AccountEntity validateApiKey(String apiKey) {
        String hashedKey = hashSha256(apiKey); // Computa o hash da chave recebida no header
        return accountRepository.findByApiKeyAndStatus(hashedKey, "ACTIVE")
                .orElseThrow(() -> new UnauthorizedException("X-API-Key inválida ou conta inativa."));
    }

    private String hashSha256(String input) {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(input.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(hashBytes);
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR, "Erro criptográfico.");
        }
    }

    @Transactional
    public EndpointResponse createEndpoint(String apiKey, CreateEndpointRequest request) {
        AccountEntity account = validateApiKey(apiKey);

        EndpointEntity entity = new EndpointEntity();
        entity.setId("end_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16));
        entity.setAccountId(account.getId());
        entity.setUrl(request.url());
        entity.setStatus("ACTIVE");
        entity.setCreatedAt(LocalDateTime.now());

        String generatedSecret = "whsec_" + UUID.randomUUID().toString().replace("-", "").substring(0, 24);
        entity.setSecretKey(generatedSecret);

        String eventsCommaSeparated = String.join(",", request.eventsEnabled());
        entity.setEventsEnabled(eventsCommaSeparated);

        endpointRepository.save(entity);

        return new EndpointResponse(
                entity.getId(), entity.getUrl(), entity.getSecretKey(),
                entity.getEventsEnabled(), entity.getStatus(), entity.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<EndpointResponse> listEndpoints(String apiKey) {
        AccountEntity account = validateApiKey(apiKey);

        return endpointRepository.findByAccountId(account.getId()).stream()
                .map(entity -> new EndpointResponse(
                        entity.getId(), entity.getUrl(), entity.getSecretKey(),
                        entity.getEventsEnabled(), entity.getStatus(), entity.getCreatedAt()
                ))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Page<DeliveryLogResponse> getEndpointLogs(String apiKey, String endpointId, Pageable pageable) {
        validateApiKey(apiKey);

        Page<WebhookDeliveryLogEntity> logsPage = deliveryLogRepository.findByEndpointId(endpointId, pageable);

        return logsPage.map(log -> new DeliveryLogResponse(
                log.getId(),
                log.getEventId(),
                log.getAttempt(),
                log.getResponseStatus(),
                log.getResponseBody(),
                log.getErrorMessage(),
                log.getLatencyMs(),
                log.getCreatedAt()
        ));
    }


    @Transactional
    public void triggerManualRetry(String apiKey, Map<String, Object> retryPayload) {

        validateApiKey(apiKey);
        try {
            rabbitTemplate.convertAndSend("webhookos.exchange", "webhook.ingest.routing", retryPayload);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Falha ao postar re-disparo no RabbitMQ.");
        }
    }
}