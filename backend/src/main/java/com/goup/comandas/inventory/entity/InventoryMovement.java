package com.goup.comandas.inventory.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "inventory_movements")
public class InventoryMovement {
    @Id
    private UUID id;
    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;
    @Column(name = "product_id", nullable = false)
    private UUID productId;
    @Column(nullable = false, length = 40)
    private String type;
    @Column(nullable = false, precision = 15, scale = 3)
    private BigDecimal quantity;
    @Column(name = "previous_quantity", nullable = false, precision = 15, scale = 3)
    private BigDecimal previousQuantity;
    @Column(name = "new_quantity", nullable = false, precision = 15, scale = 3)
    private BigDecimal newQuantity;
    @Column(length = 500)
    private String reason;
    @Column(name = "reference_type", length = 50)
    private String referenceType;
    @Column(name = "reference_id")
    private UUID referenceId;
    @Column(name = "cost_amount", precision = 15, scale = 2)
    private BigDecimal costAmount;
    @Column(name = "created_by")
    private UUID createdBy;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected InventoryMovement() {}

    public static InventoryMovement initial(UUID tenantId, UUID productId, UUID createdBy, BigDecimal quantity) {
        InventoryMovement movement = change(tenantId, productId, "ENTRY", quantity, BigDecimal.ZERO,
                quantity, "Estoque inicial", null, null, createdBy, null);
        return movement;
    }

    public static InventoryMovement change(UUID tenantId, UUID productId, String type, BigDecimal quantity,
                                           BigDecimal previous, BigDecimal next, String reason,
                                           String referenceType, UUID referenceId, UUID createdBy, BigDecimal costAmount) {
        InventoryMovement movement = new InventoryMovement();
        movement.id = UUID.randomUUID();
        movement.tenantId = tenantId;
        movement.productId = productId;
        movement.type = type;
        movement.quantity = quantity;
        movement.previousQuantity = previous;
        movement.newQuantity = next;
        movement.reason = reason;
        movement.referenceType = referenceType;
        movement.referenceId = referenceId;
        movement.costAmount = costAmount;
        movement.createdBy = createdBy;
        movement.createdAt = Instant.now();
        return movement;
    }
    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public UUID getProductId() { return productId; }
    public String getType() { return type; }
    public BigDecimal getQuantity() { return quantity; }
    public BigDecimal getPreviousQuantity() { return previousQuantity; }
    public BigDecimal getNewQuantity() { return newQuantity; }
    public String getReason() { return reason; }
    public String getReferenceType() { return referenceType; }
    public UUID getReferenceId() { return referenceId; }
    public BigDecimal getCostAmount() { return costAmount; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
}
