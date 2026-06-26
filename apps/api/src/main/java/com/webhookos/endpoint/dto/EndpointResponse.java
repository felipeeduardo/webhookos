package com.webhookos.endpoint.dto;

import java.time.LocalDateTime;

public record EndpointResponse(
        String id,
        String url,
        String secretKey,
        String eventsEnabled,
        String status,
        LocalDateTime createdAt
) {}