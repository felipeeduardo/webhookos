package com.webhookos.queue.consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Component
public class WebhookRestClient {

    private static final Logger log = LoggerFactory.getLogger(WebhookRestClient.class);
    private final RestClient restClient;

    public WebhookRestClient() {
        // Configura o cliente HTTP com timeout agressivo de 10 segundos
        this.restClient = RestClient.builder()
            .requestFactory(new org.springframework.http.client.SimpleClientHttpRequestFactory() {{
                setConnectTimeout(5000);
                setReadTimeout(5000);
            }})
            .build();
    }

    public int sendWebhook(String url, String payload, String signature) {
        try {
            log.info("Despachando requisição HTTP POST para: {}", url);
            
            ResponseEntity<Void> response = restClient.post()
                .uri(url)
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-WebhookOS-Signature", signature) // Envia a assinatura de segurança
                .header("User-Agent", "WebhookOS-Engine/1.0")
                .body(payload).retrieve()
                .toBodilessEntity();
                
            return response.getStatusCode().value();
            
        } catch (org.springframework.web.client.HttpStatusCodeException e) {
            log.warn("Servidor de destino respondeu com erro HTTP: {}", e.getStatusCode().value());
            return e.getStatusCode().value();
        } catch (Exception e) {
            log.error("Falha de rede ou timeout ao conectar com o destino: {}", e.getMessage());
            return 599; // Código fictício para erros internos/timeout de rede
        }
    }
}
