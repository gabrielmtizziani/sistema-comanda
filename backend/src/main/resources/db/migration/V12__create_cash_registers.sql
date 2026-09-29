CREATE TABLE cash_registers (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    status VARCHAR(20) NOT NULL,
    opening_amount NUMERIC(15,2) NOT NULL,
    opened_by UUID NOT NULL REFERENCES users(id),
    opened_at TIMESTAMPTZ NOT NULL,
    expected_amount NUMERIC(15,2) NOT NULL,
    counted_amount NUMERIC(15,2),
    difference_amount NUMERIC(15,2),
    closed_by UUID REFERENCES users(id),
    closed_at TIMESTAMPTZ,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_cash_register_status CHECK (status IN ('OPEN','CLOSED')),
    CONSTRAINT ck_cash_register_amounts CHECK (opening_amount >= 0 AND expected_amount >= 0)
);
CREATE UNIQUE INDEX uk_cash_register_open_tenant ON cash_registers (tenant_id) WHERE status = 'OPEN';
CREATE INDEX idx_cash_register_tenant_opened ON cash_registers (tenant_id, opened_at DESC);

CREATE TABLE cash_movements (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    cash_register_id UUID NOT NULL REFERENCES cash_registers(id),
    type VARCHAR(40) NOT NULL,
    amount NUMERIC(15,2) NOT NULL,
    payment_method VARCHAR(30),
    sale_id UUID,
    reason VARCHAR(500),
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_cash_movement_type CHECK (type IN ('OPENING','SALE','SUPPLY','WITHDRAWAL','REFUND','ADJUSTMENT')),
    CONSTRAINT ck_cash_movement_amount CHECK (amount >= 0)
);
CREATE INDEX idx_cash_movements_tenant_register ON cash_movements (tenant_id, cash_register_id, created_at);
