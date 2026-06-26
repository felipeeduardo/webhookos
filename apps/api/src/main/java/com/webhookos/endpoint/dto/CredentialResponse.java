package com.webhookos.endpoint.dto;

public record CredentialResponse(
        String rawApiKey,     // A chave em texto puro (ex: wh_os_live_abcdef...) exibida SÓ AGORA
        String status
) {}