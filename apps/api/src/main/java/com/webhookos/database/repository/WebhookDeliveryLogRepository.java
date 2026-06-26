package com.webhookos.database.repository;

import com.webhookos.database.entity.WebhookDeliveryLogEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface WebhookDeliveryLogRepository extends JpaRepository<WebhookDeliveryLogEntity, String> {

    @Query(
            value = "SELECT l FROM WebhookDeliveryLogEntity l " +
                    "JOIN WebhookEventEntity e ON l.eventId = e.id " +
                    "WHERE e.endpointId = :endpointId",
            countQuery = "SELECT COUNT(l) FROM WebhookDeliveryLogEntity l " +
                    "JOIN WebhookEventEntity e ON l.eventId = e.id " +
                    "WHERE e.endpointId = :endpointId"
    )
    Page<WebhookDeliveryLogEntity> findByEndpointId(
            @Param("endpointId") String endpointId,
            Pageable pageable
    );
}
