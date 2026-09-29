package com.goup.comandas.inventory.dto;

import com.goup.comandas.inventory.entity.InventoryMovement;
import com.goup.comandas.product.entity.Product;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class InventoryDto {
    private InventoryDto() {}
    public record Entry(@NotNull UUID productId, @NotNull @DecimalMin("0.001") @Digits(integer=12, fraction=3) BigDecimal quantity,
                        @DecimalMin("0") @Digits(integer=13, fraction=2) BigDecimal cost,
                        @NotBlank @Size(max=500) String reason) {}
    public record Adjustment(@NotNull UUID productId, @NotNull @DecimalMin("0") @Digits(integer=12, fraction=3) BigDecimal newQuantity,
                             @NotBlank @Size(max=500) String reason) {}
    public record Stock(UUID productId, String productName, String sku, BigDecimal stockQuantity,
                        BigDecimal minimumStock, boolean lowStock, boolean active) {
        public static Stock from(Product product) {
            return new Stock(product.getId(), product.getName(), product.getSku(), product.getStockQuantity(),
                    product.getMinimumStock(), product.isTrackStock() && product.getStockQuantity().compareTo(product.getMinimumStock()) <= 0,
                    product.isActive());
        }
    }
    public record Movement(UUID id, UUID productId, String productName, String type, BigDecimal quantity, BigDecimal previousQuantity,
                           BigDecimal newQuantity, String reason, String referenceType, UUID referenceId,
                           BigDecimal costAmount, UUID createdBy, Instant createdAt) {
        public static Movement from(InventoryMovement movement, String productName) {
            return new Movement(movement.getId(), movement.getProductId(), productName, movement.getType(), movement.getQuantity(),
                    movement.getPreviousQuantity(), movement.getNewQuantity(), movement.getReason(),
                    movement.getReferenceType(), movement.getReferenceId(), movement.getCostAmount(),
                    movement.getCreatedBy(), movement.getCreatedAt());
        }
    }
    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {}
}
