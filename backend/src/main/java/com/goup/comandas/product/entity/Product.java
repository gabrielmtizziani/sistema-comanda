package com.goup.comandas.product.entity;

import com.goup.comandas.category.entity.Category;
import com.goup.comandas.shared.entity.BaseEntity;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "products")
public class Product extends BaseEntity {
    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(nullable = false, length = 160)
    private String name;
    @Column(length = 500)
    private String description;
    @Column(length = 80)
    private String sku;
    @Column(name = "sale_price", nullable = false, precision = 15, scale = 2)
    private BigDecimal salePrice;
    @Column(name = "cost_price", precision = 15, scale = 2)
    private BigDecimal costPrice;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ProductUnit unit;
    @Column(name = "track_stock", nullable = false)
    private boolean trackStock;
    @Column(name = "stock_quantity", nullable = false, precision = 15, scale = 3)
    private BigDecimal stockQuantity = BigDecimal.ZERO;
    @Column(name = "minimum_stock", nullable = false, precision = 15, scale = 3)
    private BigDecimal minimumStock = BigDecimal.ZERO;
    @Column(nullable = false)
    private boolean active = true;

    protected Product() {}

    public Product(UUID tenantId, Category category) {
        this.tenantId = tenantId;
        this.category = category;
    }

    public void update(Category category, String name, String description, String sku,
                       BigDecimal salePrice, BigDecimal costPrice, ProductUnit unit,
                       boolean trackStock, BigDecimal minimumStock) {
        this.category = category;
        this.name = name.trim();
        this.description = description == null || description.isBlank() ? null : description.trim();
        this.sku = sku == null || sku.isBlank() ? null : sku.trim();
        this.salePrice = salePrice;
        this.costPrice = costPrice;
        this.unit = unit;
        this.trackStock = trackStock;
        this.minimumStock = minimumStock == null ? BigDecimal.ZERO : minimumStock;
    }

    public void setInitialStock(BigDecimal quantity) { this.stockQuantity = quantity; }
    public void setStockQuantity(BigDecimal quantity) { this.stockQuantity = quantity; }
    public void setActive(boolean active) { this.active = active; }
    public UUID getTenantId() { return tenantId; }
    public Category getCategory() { return category; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getSku() { return sku; }
    public BigDecimal getSalePrice() { return salePrice; }
    public BigDecimal getCostPrice() { return costPrice; }
    public ProductUnit getUnit() { return unit; }
    public boolean isTrackStock() { return trackStock; }
    public BigDecimal getStockQuantity() { return stockQuantity; }
    public BigDecimal getMinimumStock() { return minimumStock; }
    public boolean isActive() { return active; }
}
