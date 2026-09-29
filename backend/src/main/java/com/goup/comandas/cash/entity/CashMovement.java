package com.goup.comandas.cash.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name="cash_movements")
public class CashMovement {
    @Id private UUID id;
    @Column(name="tenant_id", nullable=false, updatable=false) private UUID tenantId;
    @Column(name="cash_register_id", nullable=false, updatable=false) private UUID cashRegisterId;
    @Column(nullable=false, length=40) private String type;
    @Column(nullable=false, precision=15, scale=2) private BigDecimal amount;
    @Column(name="payment_method", length=30) private String paymentMethod;
    @Column(name="sale_id") private UUID saleId;
    @Column(length=500) private String reason;
    @Column(name="created_by", nullable=false, updatable=false) private UUID createdBy;
    @Column(name="created_at", nullable=false, updatable=false) private Instant createdAt;
    protected CashMovement() {}
    public CashMovement(UUID tenantId, UUID registerId, String type, BigDecimal amount, String method,
                        UUID saleId, String reason, UUID userId) {
        id=UUID.randomUUID(); this.tenantId=tenantId; cashRegisterId=registerId; this.type=type;
        this.amount=amount; paymentMethod=method; this.saleId=saleId; this.reason=reason;
        createdBy=userId; createdAt=Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public UUID getCashRegisterId() { return cashRegisterId; }
    public String getType() { return type; }
    public BigDecimal getAmount() { return amount; }
    public String getPaymentMethod() { return paymentMethod; }
    public UUID getSaleId() { return saleId; }
    public String getReason() { return reason; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
}
