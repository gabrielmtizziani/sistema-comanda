package com.goup.comandas.tab.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "tab_items")
public class TabItem {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false, updatable = false) private UUID tenantId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tab_id", nullable = false, updatable = false) private Tab tab;
    @Column(name = "product_id", nullable = false, updatable = false) private UUID productId;
    @Column(name = "product_name_snapshot", nullable = false, length = 160) private String productNameSnapshot;
    @Column(name = "unit_price", nullable = false, precision = 15, scale = 2) private BigDecimal unitPrice;
    @Column(nullable = false, precision = 15, scale = 3) private BigDecimal quantity;
    @Column(nullable = false, precision = 15, scale = 2) private BigDecimal subtotal;
    @Column(length = 1000) private String notes;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30) private TabItemStatus status = TabItemStatus.ACTIVE;
    @Column(name = "created_by", nullable = false, updatable = false) private UUID createdBy;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "cancelled_by") private UUID cancelledBy;
    @Column(name = "cancelled_at") private Instant cancelledAt;
    @Column(name = "cancel_reason", length = 500) private String cancelReason;
    @Version @Column(nullable = false) private Long version;

    protected TabItem() {}
    public TabItem(UUID tenantId, Tab tab, UUID productId, String productName, BigDecimal unitPrice,
                   BigDecimal quantity, String notes, UUID createdBy) {
        this.id = UUID.randomUUID();
        this.tenantId = tenantId;
        this.tab = tab;
        this.productId = productId;
        this.productNameSnapshot = productName;
        this.unitPrice = unitPrice;
        this.createdBy = createdBy;
        this.createdAt = Instant.now();
        update(quantity, notes);
    }
    public void update(BigDecimal quantity, String notes) {
        this.quantity = quantity;
        this.notes = notes == null || notes.isBlank() ? null : notes.trim();
        this.subtotal = unitPrice.multiply(quantity).setScale(2, RoundingMode.HALF_UP);
    }
    public void cancel(UUID userId, String reason) {
        status = TabItemStatus.CANCELLED;
        cancelledBy = userId;
        cancelledAt = Instant.now();
        cancelReason = reason.trim();
    }
    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public Tab getTab() { return tab; }
    public UUID getProductId() { return productId; }
    public String getProductNameSnapshot() { return productNameSnapshot; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public BigDecimal getQuantity() { return quantity; }
    public BigDecimal getSubtotal() { return subtotal; }
    public String getNotes() { return notes; }
    public TabItemStatus getStatus() { return status; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public UUID getCancelledBy() { return cancelledBy; }
    public Instant getCancelledAt() { return cancelledAt; }
    public String getCancelReason() { return cancelReason; }
}
