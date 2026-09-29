package com.goup.comandas.cash.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="cash_registers")
public class CashRegister {
    @Id private UUID id;
    @Column(name="tenant_id", nullable=false, updatable=false) private UUID tenantId;
    @Column(nullable=false, length=20) private String status;
    @Column(name="opening_amount", nullable=false, precision=15, scale=2) private BigDecimal openingAmount;
    @Column(name="opened_by", nullable=false, updatable=false) private UUID openedBy;
    @Column(name="opened_at", nullable=false, updatable=false) private Instant openedAt;
    @Column(name="expected_amount", nullable=false, precision=15, scale=2) private BigDecimal expectedAmount;
    @Column(name="counted_amount", precision=15, scale=2) private BigDecimal countedAmount;
    @Column(name="difference_amount", precision=15, scale=2) private BigDecimal differenceAmount;
    @Column(name="closed_by") private UUID closedBy;
    @Column(name="closed_at") private Instant closedAt;
    @Version @Column(nullable=false) private Long version;
    protected CashRegister() {}
    public CashRegister(UUID tenantId, UUID userId, BigDecimal amount) {
        id=UUID.randomUUID(); this.tenantId=tenantId; status="OPEN"; openingAmount=amount;
        openedBy=userId; openedAt=Instant.now(); expectedAmount=amount;
    }
    public void supply(BigDecimal amount) { expectedAmount=expectedAmount.add(amount); }
    public void withdrawal(BigDecimal amount) { expectedAmount=expectedAmount.subtract(amount); }
    public void close(UUID userId, BigDecimal counted) {
        status="CLOSED"; closedBy=userId; closedAt=Instant.now(); countedAmount=counted;
        differenceAmount=counted.subtract(expectedAmount);
    }
    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public String getStatus() { return status; }
    public BigDecimal getOpeningAmount() { return openingAmount; }
    public UUID getOpenedBy() { return openedBy; }
    public Instant getOpenedAt() { return openedAt; }
    public BigDecimal getExpectedAmount() { return expectedAmount; }
    public BigDecimal getCountedAmount() { return countedAmount; }
    public BigDecimal getDifferenceAmount() { return differenceAmount; }
    public UUID getClosedBy() { return closedBy; }
    public Instant getClosedAt() { return closedAt; }
}
