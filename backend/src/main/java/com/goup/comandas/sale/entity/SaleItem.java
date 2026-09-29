package com.goup.comandas.sale.entity;

import com.goup.comandas.tab.entity.TabItem;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;

@Entity @Table(name="sale_items")
public class SaleItem {
    @Id private UUID id;
    @Column(name="tenant_id", nullable=false, updatable=false) private UUID tenantId;
    @Column(name="sale_id", nullable=false, updatable=false) private UUID saleId;
    @Column(name="product_id", nullable=false, updatable=false) private UUID productId;
    @Column(name="product_name_snapshot", nullable=false, length=160) private String productNameSnapshot;
    @Column(name="unit_price", nullable=false, precision=15, scale=2) private BigDecimal unitPrice;
    @Column(nullable=false, precision=15, scale=3) private BigDecimal quantity;
    @Column(nullable=false, precision=15, scale=2) private BigDecimal subtotal;
    protected SaleItem() {}
    public SaleItem(UUID tenantId, UUID saleId, TabItem item) {
        id=UUID.randomUUID(); this.tenantId=tenantId; this.saleId=saleId; productId=item.getProductId();
        productNameSnapshot=item.getProductNameSnapshot(); unitPrice=item.getUnitPrice();
        quantity=item.getQuantity(); subtotal=item.getSubtotal();
    }
    public UUID getId() { return id; }
    public UUID getProductId() { return productId; }
    public String getProductNameSnapshot() { return productNameSnapshot; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public BigDecimal getQuantity() { return quantity; }
    public BigDecimal getSubtotal() { return subtotal; }
}
