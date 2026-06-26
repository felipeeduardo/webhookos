package com.webhookos.ingestion.service;

import com.webhookos.database.entity.AccountEntity;
import com.webhookos.database.entity.EndpointEntity;
import com.webhookos.database.entity.WebhookEventEntity;
import com.webhookos.database.repository.AccountRepository;
import com.webhookos.database.repository.EndpointRepository;
import com.webhookos.database.repository.WebhookEventRepository;
import com.webhookos.ingestion.dto.WebhookRequest;
import com.webhookos.queue.producer.WebhookEventProducer;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
public class IngestionService {

    private final AccountRepository accountRepository;
    private final EndpointRepository endpointRepository;
    private final WebhookEventRepository eventRepository;
    private final ObjectMapper objectMapper;
    private final WebhookEventProducer eventProducer;

    public IngestionService(AccountRepository accountRepository,
                            EndpointRepository endpointRepository,
                            WebhookEventRepository eventRepository,
                            ObjectMapper objectMapper,
                            WebhookEventProducer eventProducer) {
        this.accountRepository = accountRepository;
        this.endpointRepository = endpointRepository;
        this.eventRepository = eventRepository;
        this.objectMapper = objectMapper;
        this.eventProducer = eventProducer;
    }

    @Transactional
    public void processIngestion(String apiKey, WebhookRequest request) {
        // 1. Valida a API Key no banco de dados
        String hashedKey = hashSha256(apiKey);
        AccountEntity account = accountRepository.findByApiKeyAndStatus(hashedKey, "ACTIVE")
                .orElseThrow(() -> new com.webhookos.core.exception.UnauthorizedException("X-API-Key inválida ou conta inativa."));

        // 2. Busca os endpoints do cliente que estão escutando este tipo de evento (ex: payment.created)
        List<EndpointEntity> endpoints = endpointRepository.findByAccountIdAndStatusAndEventsEnabledContaining(
                account.getId(), "ACTIVE", request.eventType());

        if (endpoints.isEmpty()) {
            // Se o cliente não tem nenhuma URL configurada para esse evento, não precisamos fazer nada
            return;
        }

        List<String> generatedEventIds = new ArrayList<>();

        // 3. Para cada destino configurado, cria um registro de disparo isolado
        for (EndpointEntity endpoint : endpoints) {
            WebhookEventEntity entity = new WebhookEventEntity();
            String generatedEventId = UUID.randomUUID().toString();

            entity.setId(generatedEventId);
            entity.setAccountId(account.getId());
            entity.setEndpointId(endpoint.getId()); // Vincula ao endpoint real
            entity.setEventType(request.eventType());

            try {
                entity.setPayload(objectMapper.writeValueAsString(request.payload()));
            } catch (Exception e) {
                throw new RuntimeException("Erro ao serializar o payload", e);
            }

            entity.setCurrentStatus("PENDING");
            entity.setCreatedAt(LocalDateTime.now());
            entity.setNextAttemptAt(LocalDateTime.now());

            eventRepository.save(entity);
            generatedEventIds.add(generatedEventId);
        }

        // 4. Só envia os IDs para a fila após o commit seguro no Postgres
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    for (String eventId : generatedEventIds) {
                        eventProducer.sendToQueue(eventId);
                    }
                }
            });
        }
    }

    private String hashSha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Erro criptográfico.");
        }
    }
}
