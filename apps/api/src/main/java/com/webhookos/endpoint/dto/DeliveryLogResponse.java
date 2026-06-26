package com.webhookos.endpoint.dto;

import java.time.LocalDateTime;

public record DeliveryLogResponse(
        String id,
        String eventId,
        Integer attempt,
        Integer responseStatus,
        String responseBody,
        String errorMessage,
        Long latencyMs,
        LocalDateTime createdAt
) {}