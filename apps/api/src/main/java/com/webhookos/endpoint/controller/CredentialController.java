package com.webhookos.endpoint.controller;

import com.webhookos.endpoint.dto.CredentialResponse;
import com.webhookos.endpoint.service.CredentialService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/credentials")
@CrossOrigin(origins = "http://localhost:3000")
public class CredentialController {

    private final CredentialService credentialService;

    public CredentialController(CredentialService credentialService) {
        this.credentialService = credentialService;
    }

    @PostMapping("/rotate")
    public ResponseEntity<CredentialResponse> rotateKey(@RequestHeader("X-API-Key") String currentApiKey) {
        CredentialResponse response = credentialService.rotateApiKey(currentApiKey);
        return ResponseEntity.ok(response);
    }
}