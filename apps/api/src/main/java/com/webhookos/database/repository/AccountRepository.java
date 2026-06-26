package com.webhookos.database.repository;

import com.webhookos.database.entity.AccountEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface AccountRepository extends JpaRepository<AccountEntity, String> {
    // Busca a conta usando a API Key recebida no Header
    Optional<AccountEntity> findByApiKeyAndStatus(String apiKey, String status);
}