CREATE TABLE tab_items (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    tab_id UUID NOT NULL REFERENCES tabs(id),
    product_id UUID NOT NULL REFERENCES products(id),
    product_name_snapshot VARCHAR(160) NOT NULL,
    unit_price NUMERIC(15,2) NOT NULL,
    quantity NUMERIC(15,3) NOT NULL,
    subtotal NUMERIC(15,2) NOT NULL,
    notes VARCHAR(1000),
    status VARCHAR(30) NOT NULL,
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL,
    cancelled_by UUID REFERENCES users(id),
    cancelled_at TIMESTAMPTZ,
    cancel_reason VARCHAR(500),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_tab_items_status CHECK (status IN ('ACTIVE','CANCELLED')),
    CONSTRAINT ck_tab_items_quantities CHECK (unit_price >= 0 AND quantity > 0 AND subtotal >= 0)
);
CREATE INDEX idx_tab_items_tenant_tab ON tab_items (tenant_id, tab_id, created_at);
