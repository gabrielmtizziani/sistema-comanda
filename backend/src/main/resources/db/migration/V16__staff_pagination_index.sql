CREATE INDEX idx_users_tenant_name_id ON users (tenant_id, name, id);
-- O login usa apenas e-mail; sem unicidade global, contas de tenants distintos seriam ambíguas.
CREATE UNIQUE INDEX uk_users_email_global_normalized ON users (LOWER(email));
CREATE INDEX idx_cash_register_tenant_status_opened ON cash_registers (tenant_id, status, opened_at DESC);
