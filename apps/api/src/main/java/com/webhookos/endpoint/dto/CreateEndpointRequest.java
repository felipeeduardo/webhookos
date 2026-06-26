package com.webhookos.endpoint.dto;

import java.util.List;

public record CreateEndpointRequest(
        String url,
        List<String> eventsEnabled
) {}