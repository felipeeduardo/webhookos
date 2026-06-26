package com.webhookos.endpoint.service;

import com.webhookos.core.exception.UnauthorizedException;
import com.webhookos.database.entity.AccountEntity;
import com.webhookos.database.repository.AccountRepository;
import com.webhookos.endpoint.dto.CredentialResponse;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;

@Service
public class CredentialService {

    private final AccountRepository accountRepository;
    private final RabbitTemplate rabbitTemplate;

    public CredentialService(AccountRepository accountRepository, RabbitTemplate rabbitTemplate) {
        this.accountRepository = accountRepository;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Transactional
    public CredentialResponse rotateApiKey(String currentApiKey) {
        if (currentApiKey == null || currentApiKey.isBlank()) {
            throw new UnauthorizedException("A chave de API atual não foi fornecida.");
        }

        // 1. 🔍 ORDEM DE EXECUÇÃO: Aplica o hash na chave de texto puro enviada pelo cliente
        String hashedCurrentKey = hashSha256(currentApiKey);

        // 2. Busca no banco de dados utilizando o HASH calculado
        AccountEntity account = accountRepository.findByApiKeyAndStatus(hashedCurrentKey, "ACTIVE")
                .orElseThrow(() -> new UnauthorizedException("Credencial atual inválida ou conta inativa."));

        // 3. 🎲 Geração Segura da Nova API Key (Texto Puro)
        String rawNewKey = generateSecureRandomKey();

        // 4. 🔒 Geração do Hash SHA-256 para persistência segura da nova chave
        String hashedNewKey = hashSha256(rawNewKey);

        // 5. Atualiza o registro da entidade
        account.setApiKey(hashedNewKey);
        //account.setUpdatedAt(LocalDateTime.now());

        // 6. 🚀 FORÇA o Commit imediato no banco de dados para evitar 401 por delay de transação
        accountRepository.saveAndFlush(account);

        // 5. 📨 Publicação Assíncrona no RabbitMQ para disparo do E-mail
        // Modifique as chaves da exchange/routing de acordo com sua infra do Rabbit
        Map<String, Object> emailEvent = Map.of(
                "accountId", account.getId(),
                "accountName", account.getName(),
                "action", "API_KEY_ROTATED",
                "maskedKey", "wh_os_live_****" + rawNewKey.substring(rawNewKey.length() - 6)
        );

        try {
            rabbitTemplate.convertAndSend("webhookos.exchange", "mail.notification.routing", emailEvent);
        } catch (Exception e) {
            // Logamos o erro mas não quebramos a transação se o broker oscilar, ou aplicamos fallback outbox
            System.err.println("Falha ao enfileirar notificação de e-mail: " + e.getMessage());
        }

        // 6. 💎 Retorna a chave em texto puro APENAS NESTA CHAMADA
        return new CredentialResponse(rawNewKey, account.getStatus());
    }

    private String generateSecureRandomKey() {
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[24];
        random.nextBytes(bytes);
        // Gera um token limpo encodado em Base64 URL-safe sem preenchimentos
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        return "wh_os_live_" + token;
    }

    private String hashSha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashBytes); // Transforma em string hexadecimal
        } catch (NoSuchAlgorithmException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Erro crítico de criptografia.");
        }
    }
}