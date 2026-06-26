package com.webhookos.endpoint.controller;

import com.webhookos.endpoint.dto.CreateEndpointRequest;
import com.webhookos.endpoint.dto.DeliveryLogResponse;
import com.webhookos.endpoint.dto.EndpointResponse;
import com.webhookos.endpoint.service.EndpointService;
import com.webhookos.ingestion.controller.WebhookIngestionController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequestMapping("/v1/endpoints")
@CrossOrigin(origins = "http://localhost:3000")
public class EndpointController {

    private final EndpointService endpointService;
    private static final Logger log = LoggerFactory.getLogger(EndpointController.class);

    public EndpointController(EndpointService endpointService) {
        this.endpointService = endpointService;
    }

    @PostMapping
    public ResponseEntity<EndpointResponse> create(
            @RequestHeader("X-API-Key") String apiKey,
            @RequestBody CreateEndpointRequest request) {

        EndpointResponse response = endpointService.createEndpoint(apiKey, request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<EndpointResponse>> list(
            @RequestHeader("X-API-Key") String apiKey) {

        List<EndpointResponse> response = endpointService.listEndpoints(apiKey);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{endpointId}/logs")
    public ResponseEntity<Page<com.webhookos.endpoint.dto.DeliveryLogResponse>> getLogs(
            @RequestHeader("X-API-Key") String apiKey,
            @PathVariable String endpointId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());

        Page<DeliveryLogResponse> response = endpointService.getEndpointLogs(apiKey, endpointId, pageable);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/logs/{logId}/retry")
    public ResponseEntity<Void> retryLogManual(
            @RequestHeader("X-API-Key") String apiKey,
            @PathVariable("logId") String logId,
            @RequestBody java.util.Map<String, Object> retryPayloadBody
    ) {
        endpointService.triggerManualRetry(apiKey, retryPayloadBody);
        return ResponseEntity.ok().build();
    }
}