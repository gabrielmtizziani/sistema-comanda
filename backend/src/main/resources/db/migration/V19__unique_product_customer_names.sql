DROP INDEX uk_categories_tenant_name_normalized;
CREATE UNIQUE INDEX uk_categories_tenant_name_normalized ON categories (tenant_id, LOWER(BTRIM(name)));
CREATE UNIQUE INDEX uk_products_tenant_name_normalized ON products (tenant_id, LOWER(BTRIM(name)));
CREATE UNIQUE INDEX uk_customers_tenant_name_normalized ON customers (tenant_id, LOWER(BTRIM(name)));
