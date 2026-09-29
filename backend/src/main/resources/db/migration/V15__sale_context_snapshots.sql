ALTER TABLE sales ADD COLUMN tab_number BIGINT;
ALTER TABLE sales ADD COLUMN customer_name VARCHAR(160);
ALTER TABLE sales ADD COLUMN table_number INTEGER;
ALTER TABLE sales ADD COLUMN created_by_name VARCHAR(120);

UPDATE sales s SET tab_number = t.number,
                   customer_name = c.name,
                   table_number = rt.number,
                   created_by_name = u.name
FROM tabs t
LEFT JOIN customers c ON c.id = t.customer_id
LEFT JOIN restaurant_tables rt ON rt.id = t.restaurant_table_id
JOIN users u ON u.id = t.closed_by
WHERE s.tab_id = t.id;

ALTER TABLE sales ALTER COLUMN tab_number SET NOT NULL;
ALTER TABLE sales ALTER COLUMN created_by_name SET NOT NULL;
CREATE INDEX idx_sales_tenant_status_created ON sales (tenant_id, status, created_at DESC);
CREATE INDEX idx_payments_tenant_method_sale ON payments (tenant_id, method, sale_id);
