CREATE TABLE sales (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    number BIGINT NOT NULL,
    tab_id UUID NOT NULL UNIQUE REFERENCES tabs(id),
    subtotal NUMERIC(15,2) NOT NULL,
    discount_amount NUMERIC(15,2) NOT NULL,
    total NUMERIC(15,2) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL,
    cancelled_by UUID REFERENCES users(id),
    cancelled_at TIMESTAMPTZ,
    cancel_reason VARCHAR(500),
    CONSTRAINT uk_sales_tenant_number UNIQUE (tenant_id, number),
    CONSTRAINT ck_sales_status CHECK (status IN ('COMPLETED','CANCELLED')),
    CONSTRAINT ck_sales_totals CHECK (subtotal >= 0 AND discount_amount >= 0 AND total >= 0)
);
CREATE INDEX idx_sales_tenant_created ON sales (tenant_id, created_at DESC);

CREATE TABLE sale_items (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    sale_id UUID NOT NULL REFERENCES sales(id),
    product_id UUID NOT NULL REFERENCES products(id),
    product_name_snapshot VARCHAR(160) NOT NULL,
    unit_price NUMERIC(15,2) NOT NULL,
    quantity NUMERIC(15,3) NOT NULL,
    subtotal NUMERIC(15,2) NOT NULL,
    CONSTRAINT ck_sale_item_amounts CHECK (unit_price >= 0 AND quantity > 0 AND subtotal >= 0)
);
CREATE INDEX idx_sale_items_tenant_sale ON sale_items (tenant_id, sale_id);

CREATE TABLE payments (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    sale_id UUID NOT NULL REFERENCES sales(id),
    method VARCHAR(30) NOT NULL,
    amount NUMERIC(15,2) NOT NULL,
    received_amount NUMERIC(15,2),
    change_amount NUMERIC(15,2) NOT NULL DEFAULT 0,
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_payment_method CHECK (method IN ('CASH','PIX','DEBIT_CARD','CREDIT_CARD','OTHER')),
    CONSTRAINT ck_payment_amounts CHECK (amount >= 0 AND change_amount >= 0)
);
CREATE INDEX idx_payments_tenant_sale ON payments (tenant_id, sale_id);
ALTER TABLE cash_movements ADD CONSTRAINT fk_cash_movements_sale FOREIGN KEY (sale_id) REFERENCES sales(id);
