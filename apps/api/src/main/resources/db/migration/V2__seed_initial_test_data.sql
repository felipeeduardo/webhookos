-- Inserindo Conta de Teste
INSERT INTO accounts (id, name, api_key, status, created_at)
VALUES ('acc_felipe_test', 'Felipe Dev', 'wh_os_live_test_12345', 'ACTIVE', NOW())
ON CONFLICT (id) DO NOTHING;

-- Inserindo Endpoint de Teste atrelado à conta acima
INSERT INTO endpoints (id, account_id, url, secret_key, events_enabled, status, created_at)
VALUES ('end_9988776655', 'acc_felipe_test', 'https://webhook.site/da000454-c97f-4c01-8e61-b45997ac15f5', 'whsec_secret123', 'payment.created', 'ACTIVE', NOW())
ON CONFLICT (id) DO NOTHING;
