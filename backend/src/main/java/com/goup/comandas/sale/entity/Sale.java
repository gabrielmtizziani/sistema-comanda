package com.goup.comandas.sale.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name="sales")
public class Sale {
    @Id private UUID id;
    @Column(name="tenant_id", nullable=false, updatable=false) private UUID tenantId;
    @Column(nullable=false, updatable=false) private long number;
    @Column(name="tab_id", nullable=false, updatable=false, unique=true) private UUID tabId;
    @Column(name="tab_number", nullable=false, updatable=false) private long tabNumber;
    @Column(name="customer_name", length=160, updatable=false) private String customerName;
    @Column(name="table_number", updatable=false) private Integer tableNumber;
    @Column(name="created_by_name", nullable=false, length=120, updatable=false) private String createdByName;
    @Column(nullable=false, precision=15, scale=2) private BigDecimal subtotal;
    @Column(name="discount_amount", nullable=false, precision=15, scale=2) private BigDecimal discountAmount;
    @Column(nullable=false, precision=15, scale=2) private BigDecimal total;
    @Column(nullable=false, length=30) private String status="COMPLETED";
    @Column(name="created_by", nullable=false, updatable=false) private UUID createdBy;
    @Column(name="created_at", nullable=false, updatable=false) private Instant createdAt;
    @Column(name="cancelled_by") private UUID cancelledBy;
    @Column(name="cancelled_at") private Instant cancelledAt;
    @Column(name="cancel_reason", length=500) private String cancelReason;
    protected Sale() {}
    public Sale(UUID tenantId, long number, TabSnapshot tab, BigDecimal subtotal, BigDecimal discountAmount,
                BigDecimal total, UUID userId, String userName) {
        id=UUID.randomUUID(); this.tenantId=tenantId; this.number=number; this.tabId=tab.id();
        tabNumber=tab.number(); customerName=tab.customerName(); tableNumber=tab.tableNumber(); createdByName=userName;
        this.subtotal=subtotal; this.discountAmount=discountAmount; this.total=total;
        createdBy=userId; createdAt=Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public long getNumber() { return number; }
    public UUID getTabId() { return tabId; }
    public long getTabNumber() { return tabNumber; }
    public String getCustomerName() { return customerName; }
    public Integer getTableNumber() { return tableNumber; }
    public String getCreatedByName() { return createdByName; }
    public BigDecimal getSubtotal() { return subtotal; }
    public BigDecimal getDiscountAmount() { return discountAmount; }
    public BigDecimal getTotal() { return total; }
    public Instant getCreatedAt() { return createdAt; }
    public String getStatus() { return status; }
    public UUID getCreatedBy() { return createdBy; }
    public UUID getCancelledBy() { return cancelledBy; }
    public Instant getCancelledAt() { return cancelledAt; }
    public String getCancelReason() { return cancelReason; }
    public void cancel(UUID userId, String reason) {
        status = "CANCELLED";
        cancelledBy = userId;
        cancelledAt = Instant.now();
        cancelReason = reason.trim();
    }
    public record TabSnapshot(UUID id, long number, String customerName, Integer tableNumber) {}
}
