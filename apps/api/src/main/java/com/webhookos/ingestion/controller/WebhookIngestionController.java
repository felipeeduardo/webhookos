package com.webhookos.ingestion.controller;

import com.webhookos.ingestion.dto.WebhookRequest;
import com.webhookos.ingestion.service.IngestionService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/events")
@CrossOrigin(origins = "http://localhost:3000")
public class WebhookIngestionController {

    private static final Logger log = LoggerFactory.getLogger(WebhookIngestionController.class);
    private final IngestionService ingestionService;

    public WebhookIngestionController(IngestionService ingestionService) {
        this.ingestionService = ingestionService;
    }

    @PostMapping
    public ResponseEntity<Void> ingestEvent(
        @RequestHeader("X-API-Key") String apiKey,
        @Valid @RequestBody WebhookRequest request
    ) {
        log.info("Ingerindo evento [{}] via WebhookOS. Thread ativa: {}", request.eventType(), Thread.currentThread());
        
        ingestionService.processIngestion(apiKey, request);
        
        return ResponseEntity.status(HttpStatus.ACCEPTED).build();
    }
}
