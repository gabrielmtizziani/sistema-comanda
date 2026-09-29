CREATE TABLE restaurant_tables (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    number INTEGER NOT NULL,
    name VARCHAR(80),
    status VARCHAR(30) NOT NULL DEFAULT 'FREE',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_restaurant_tables_tenant_number UNIQUE (tenant_id, number),
    CONSTRAINT ck_restaurant_tables_number CHECK (number > 0),
    CONSTRAINT ck_restaurant_tables_status CHECK (status IN ('FREE','OCCUPIED','RESERVED','INACTIVE'))
);
CREATE INDEX idx_restaurant_tables_tenant_status ON restaurant_tables (tenant_id, status);
