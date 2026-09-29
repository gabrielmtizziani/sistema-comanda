CREATE TABLE tenant_sequences (
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    sequence_name VARCHAR(40) NOT NULL,
    current_value BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (tenant_id, sequence_name)
);

CREATE TABLE tabs (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    number BIGINT NOT NULL,
    customer_id UUID REFERENCES customers(id),
    restaurant_table_id UUID REFERENCES restaurant_tables(id),
    status VARCHAR(40) NOT NULL,
    subtotal NUMERIC(15,2) NOT NULL DEFAULT 0,
    discount_type VARCHAR(30),
    discount_value NUMERIC(15,2),
    discount_amount NUMERIC(15,2) NOT NULL DEFAULT 0,
    discount_reason VARCHAR(500),
    discount_by UUID REFERENCES users(id),
    total NUMERIC(15,2) NOT NULL DEFAULT 0,
    notes VARCHAR(1500),
    opened_by UUID NOT NULL REFERENCES users(id),
    opened_at TIMESTAMPTZ NOT NULL,
    closed_by UUID REFERENCES users(id),
    closed_at TIMESTAMPTZ,
    cancelled_by UUID REFERENCES users(id),
    cancelled_at TIMESTAMPTZ,
    cancel_reason VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_tabs_tenant_number UNIQUE (tenant_id, number),
    CONSTRAINT ck_tabs_status CHECK (status IN ('OPEN','WAITING_PAYMENT','CLOSED','CANCELLED')),
    CONSTRAINT ck_tabs_discount_type CHECK (discount_type IS NULL OR discount_type IN ('FIXED','PERCENTAGE')),
    CONSTRAINT ck_tabs_amounts CHECK (subtotal >= 0 AND discount_amount >= 0 AND total >= 0)
);
CREATE INDEX idx_tabs_tenant_status ON tabs (tenant_id, status);
CREATE INDEX idx_tabs_tenant_opened ON tabs (tenant_id, opened_at DESC);
CREATE UNIQUE INDEX uk_tabs_active_table ON tabs (tenant_id, restaurant_table_id)
    WHERE restaurant_table_id IS NOT NULL AND status IN ('OPEN','WAITING_PAYMENT');
