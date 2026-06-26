CREATE TABLE webhook_delivery_logs (
    id VARCHAR(36) PRIMARY KEY,
    event_id VARCHAR(36) NOT NULL,
    attempt INT NOT NULL,
    response_status INT NOT NULL,
    response_body TEXT,
    error_message TEXT,
    latency_ms BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_delivery_logs_event FOREIGN KEY (event_id) REFERENCES webhook_events(id) ON DELETE CASCADE
);

CREATE INDEX idx_delivery_logs_event_id ON webhook_delivery_logs(event_id);
