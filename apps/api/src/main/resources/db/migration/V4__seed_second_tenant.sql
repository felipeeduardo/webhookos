-- Cria o Tenant 2 (Empresa Concorrente/Hacker)
INSERT INTO accounts (id, name, api_key, status, created_at)
VALUES ('acc_concorrente_test', 'Empresa Invasora S/A', 'wh_os_hacker_api_key_abc123', 'ACTIVE', NOW())
ON CONFLICT (id) DO NOTHING;

-- Cria um endpoint exclusivo para essa empresa concorrente
INSERT INTO endpoints (id, account_id, url, secret_key, events_enabled, status, created_at)
VALUES ('end_hacker_9999', 'acc_concorrente_test', 'https://webhook.site/url-do-hacker', 'whsec_secret_hacker', 'payment.created', 'ACTIVE', NOW())
ON CONFLICT (id) DO NOTHING;
