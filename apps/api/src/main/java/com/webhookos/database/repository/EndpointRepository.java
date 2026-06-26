package com.webhookos.database.repository;

import com.webhookos.database.entity.EndpointEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface EndpointRepository extends JpaRepository<EndpointEntity, String> {

    List<EndpointEntity> findByAccountIdAndStatusAndEventsEnabledContaining(String accountId, String status, String eventType);

    List<EndpointEntity> findByAccountId(String accountId);
}