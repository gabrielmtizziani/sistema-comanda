package com.goup.comandas.tab.entity;

import com.goup.comandas.customer.entity.Customer;
import com.goup.comandas.shared.entity.BaseEntity;
import com.goup.comandas.shared.exception.BusinessException;
import com.goup.comandas.table.entity.RestaurantTable;
import jakarta.persistence.*;
import org.springframework.http.HttpStatus;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "tabs")
public class Tab extends BaseEntity {
    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;
    @Column(nullable = false, updatable = false)
    private long number;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id")
    private Customer customer;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "restaurant_table_id")
    private RestaurantTable restaurantTable;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private TabStatus status = TabStatus.OPEN;
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal subtotal = BigDecimal.ZERO.setScale(2);
    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", length = 30)
    private DiscountType discountType;
    @Column(name = "discount_value", precision = 15, scale = 2)
    private BigDecimal discountValue;
    @Column(name = "discount_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal discountAmount = BigDecimal.ZERO.setScale(2);
    @Column(name = "discount_reason", length = 500)
    private String discountReason;
    @Column(name = "discount_by")
    private UUID discountBy;
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal total = BigDecimal.ZERO.setScale(2);
    @Column(length = 1500)
    private String notes;
    @Column(name = "opened_by", nullable = false, updatable = false)
    private UUID openedBy;
    @Column(name = "opened_at", nullable = false, updatable = false)
    private Instant openedAt;
    @Column(name = "closed_by")
    private UUID closedBy;
    @Column(name = "closed_at")
    private Instant closedAt;
    @Column(name = "cancelled_by")
    private UUID cancelledBy;
    @Column(name = "cancelled_at")
    private Instant cancelledAt;
    @Column(name = "cancel_reason", length = 500)
    private String cancelReason;

    protected Tab() {}
    public Tab(UUID tenantId, long number, Customer customer, RestaurantTable restaurantTable, String notes, UUID openedBy) {
        this.tenantId = tenantId;
        this.number = number;
        this.customer = customer;
        this.restaurantTable = restaurantTable;
        this.notes = clean(notes);
        this.openedBy = openedBy;
        this.openedAt = Instant.now();
    }

    public void requireEditable() {
        if (status != TabStatus.OPEN) throw new BusinessException(HttpStatus.CONFLICT, "TAB_NOT_OPEN", "A comanda precisa estar aberta para esta ação.");
    }
    public void transfer(RestaurantTable table) { this.restaurantTable = table; }
    public void waitPayment() { requireEditable(); status = TabStatus.WAITING_PAYMENT; }
    public void reopen() {
        if (status != TabStatus.WAITING_PAYMENT)
            throw new BusinessException(HttpStatus.CONFLICT, "TAB_NOT_WAITING_PAYMENT", "Somente comandas aguardando pagamento podem ser reabertas.");
        status = TabStatus.OPEN;
    }
    public void close(UUID userId) {
        if (status != TabStatus.OPEN && status != TabStatus.WAITING_PAYMENT)
            throw new BusinessException(HttpStatus.CONFLICT, "TAB_ALREADY_MODIFIED", "Comanda já encerrada ou modificada.");
        status = TabStatus.CLOSED;
        closedBy = userId;
        closedAt = Instant.now();
    }
    public void cancel(UUID userId, String reason) {
        if (status == TabStatus.CANCELLED || status == TabStatus.CLOSED) throw new BusinessException(HttpStatus.CONFLICT, "TAB_NOT_OPEN", "Comanda já encerrada.");
        status = TabStatus.CANCELLED;
        cancelledBy = userId;
        cancelledAt = Instant.now();
        cancelReason = reason.trim();
    }
    public void applyDiscount(DiscountType type, BigDecimal value, String reason, UUID userId) {
        requireEditable();
        discountType = type;
        discountValue = value;
        discountReason = clean(reason);
        discountBy = type == null ? null : userId;
    }
    public void recalculate(BigDecimal newSubtotal) {
        subtotal = newSubtotal.setScale(2, RoundingMode.HALF_UP);
        if (discountType == null) discountAmount = BigDecimal.ZERO.setScale(2);
        else if (discountType == DiscountType.PERCENTAGE) {
            if (discountValue == null || discountValue.signum() < 0 || discountValue.compareTo(new BigDecimal("100")) > 0)
                throw invalidDiscount();
            discountAmount = subtotal.multiply(discountValue).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        } else {
            if (discountValue == null || discountValue.signum() < 0 || discountValue.compareTo(subtotal) > 0)
                throw invalidDiscount();
            discountAmount = discountValue.setScale(2, RoundingMode.HALF_UP);
        }
        total = subtotal.subtract(discountAmount);
    }
    private BusinessException invalidDiscount() {
        return new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_DISCOUNT", "Desconto inválido para o subtotal da comanda.");
    }
    private String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    public UUID getTenantId() { return tenantId; }
    public long getNumber() { return number; }
    public Customer getCustomer() { return customer; }
    public RestaurantTable getRestaurantTable() { return restaurantTable; }
    public TabStatus getStatus() { return status; }
    public BigDecimal getSubtotal() { return subtotal; }
    public DiscountType getDiscountType() { return discountType; }
    public BigDecimal getDiscountValue() { return discountValue; }
    public BigDecimal getDiscountAmount() { return discountAmount; }
    public String getDiscountReason() { return discountReason; }
    public UUID getDiscountBy() { return discountBy; }
    public BigDecimal getTotal() { return total; }
    public String getNotes() { return notes; }
    public UUID getOpenedBy() { return openedBy; }
    public Instant getOpenedAt() { return openedAt; }
    public Instant getClosedAt() { return closedAt; }
    public UUID getCancelledBy() { return cancelledBy; }
    public Instant getCancelledAt() { return cancelledAt; }
    public String getCancelReason() { return cancelReason; }
}
