CREATE TABLE inventory_movements (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    product_id UUID NOT NULL REFERENCES products(id),
    type VARCHAR(40) NOT NULL,
    quantity NUMERIC(15,3) NOT NULL,
    previous_quantity NUMERIC(15,3) NOT NULL,
    new_quantity NUMERIC(15,3) NOT NULL,
    reason VARCHAR(500),
    reference_type VARCHAR(50),
    reference_id UUID,
    created_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_inventory_movement_type CHECK (type IN ('ENTRY','SALE','ADJUSTMENT','SALE_CANCELLATION','MANUAL_EXIT'))
);

CREATE INDEX idx_inventory_movements_tenant_product ON inventory_movements (tenant_id, product_id, created_at DESC);
