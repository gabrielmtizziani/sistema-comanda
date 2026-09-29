package com.goup.comandas.sale.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name="payments")
public class Payment {
    @Id private UUID id;
    @Column(name="tenant_id", nullable=false, updatable=false) private UUID tenantId;
    @Column(name="sale_id", nullable=false, updatable=false) private UUID saleId;
    @Enumerated(EnumType.STRING)
    @Column(nullable=false, length=30) private PaymentMethod method;
    @Column(nullable=false, precision=15, scale=2) private BigDecimal amount;
    @Column(name="received_amount", precision=15, scale=2) private BigDecimal receivedAmount;
    @Column(name="change_amount", nullable=false, precision=15, scale=2) private BigDecimal changeAmount;
    @Column(name="created_by", nullable=false, updatable=false) private UUID createdBy;
    @Column(name="created_at", nullable=false, updatable=false) private Instant createdAt;
    protected Payment() {}
    public Payment(UUID tenantId, UUID saleId, PaymentMethod method, BigDecimal amount, BigDecimal received,
                   BigDecimal change, UUID userId) {
        id=UUID.randomUUID(); this.tenantId=tenantId; this.saleId=saleId; this.method=method;
        this.amount=amount; receivedAmount=received; changeAmount=change;
        createdBy=userId; createdAt=Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getSaleId() { return saleId; }
    public PaymentMethod getMethod() { return method; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getReceivedAmount() { return receivedAmount; }
    public BigDecimal getChangeAmount() { return changeAmount; }
}
