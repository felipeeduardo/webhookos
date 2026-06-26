CREATE TABLE accounts (
    id VARCHAR(36) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    api_key VARCHAR(100) NOT NULL UNIQUE,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL
);

CREATE TABLE endpoints (
    id VARCHAR(36) PRIMARY KEY,
    account_id VARCHAR(36) NOT NULL,
    url VARCHAR(512) NOT NULL,
    secret_key VARCHAR(100) NOT NULL,
    events_enabled VARCHAR(255) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_endpoints_account FOREIGN KEY (account_id) REFERENCES accounts(id)
);

CREATE TABLE webhook_events (
    id VARCHAR(36) PRIMARY KEY,
    account_id VARCHAR(36) NOT NULL,
    endpoint_id VARCHAR(36) NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    payload TEXT NOT NULL,
    current_status VARCHAR(20) NOT NULL,
    max_attempts INT NOT NULL DEFAULT 5,
    current_attempt INT NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_events_account FOREIGN KEY (account_id) REFERENCES accounts(id),
    CONSTRAINT fk_events_endpoint FOREIGN KEY (endpoint_id) REFERENCES endpoints(id)
);

CREATE INDEX idx_events_status_next_retry ON webhook_events(current_status, next_attempt_at);
CREATE INDEX idx_accounts_api_key ON accounts(api_key);
