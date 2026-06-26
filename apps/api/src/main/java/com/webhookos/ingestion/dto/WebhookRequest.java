package com.webhookos.ingestion.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Map;

public record WebhookRequest(
        @NotBlank(message = "O campo 'eventType' é obrigatório.")
        String eventType,

        @NotBlank(message = "O campo 'endpointId' é obrigatório.")
        String endpointId,

        @NotNull(message = "O campo 'payload' não pode ser nulo.")
        Map<String, Object> payload
) {}