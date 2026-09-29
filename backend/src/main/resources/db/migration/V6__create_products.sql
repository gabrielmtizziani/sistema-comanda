CREATE TABLE products (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    category_id UUID NOT NULL REFERENCES categories(id),
    name VARCHAR(160) NOT NULL,
    description VARCHAR(500),
    sku VARCHAR(80),
    sale_price NUMERIC(15,2) NOT NULL,
    cost_price NUMERIC(15,2),
    unit VARCHAR(30) NOT NULL,
    track_stock BOOLEAN NOT NULL DEFAULT FALSE,
    stock_quantity NUMERIC(15,3) NOT NULL DEFAULT 0,
    minimum_stock NUMERIC(15,3) NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_products_unit CHECK (unit IN ('UNIT','KG','GRAM','LITER','ML','PORTION')),
    CONSTRAINT ck_products_sale_price CHECK (sale_price >= 0),
    CONSTRAINT ck_products_cost_price CHECK (cost_price IS NULL OR cost_price >= 0),
    CONSTRAINT ck_products_stock CHECK (stock_quantity >= 0 AND minimum_stock >= 0)
);

CREATE UNIQUE INDEX uk_products_tenant_sku_normalized ON products (tenant_id, LOWER(sku)) WHERE sku IS NOT NULL;
CREATE INDEX idx_products_tenant_active ON products (tenant_id, active);
CREATE INDEX idx_products_tenant_category ON products (tenant_id, category_id);
