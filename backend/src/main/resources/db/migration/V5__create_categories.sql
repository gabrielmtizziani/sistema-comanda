CREATE TABLE categories (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    name VARCHAR(100) NOT NULL,
    display_order INTEGER NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_categories_tenant_name UNIQUE (tenant_id, name)
);

CREATE UNIQUE INDEX uk_categories_tenant_name_normalized ON categories (tenant_id, LOWER(name));
CREATE INDEX idx_categories_tenant_order ON categories (tenant_id, display_order, name);
