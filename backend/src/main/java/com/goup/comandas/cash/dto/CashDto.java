package com.goup.comandas.cash.dto;

import com.goup.comandas.cash.entity.CashMovement;
import com.goup.comandas.cash.entity.CashRegister;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class CashDto {
    private CashDto() {}
    public record Open(@NotNull @DecimalMin("0") @Digits(integer=13,fraction=2) BigDecimal openingAmount) {}
    public record Move(@NotNull @DecimalMin("0.01") @Digits(integer=13,fraction=2) BigDecimal amount,
                       @NotBlank @Size(max=500) String reason) {}
    public record Close(@NotNull @DecimalMin("0") @Digits(integer=13,fraction=2) BigDecimal countedCash) {}
    public record Movement(UUID id, String type, BigDecimal amount, String paymentMethod, UUID saleId,
                           String reason, UUID createdBy, Instant createdAt) {
        public static Movement from(CashMovement value) {
            return new Movement(value.getId(), value.getType(), value.getAmount(), value.getPaymentMethod(),
                    value.getSaleId(), value.getReason(), value.getCreatedBy(), value.getCreatedAt());
        }
    }
    public record Register(UUID id, String status, BigDecimal openingAmount, BigDecimal expectedAmount,
                           BigDecimal countedAmount, BigDecimal differenceAmount, Instant openedAt,
                           Instant closedAt, List<Movement> movements) {
        public static Register from(CashRegister value, List<CashMovement> movements) {
            return new Register(value.getId(), value.getStatus(), value.getOpeningAmount(), value.getExpectedAmount(),
                    value.getCountedAmount(), value.getDifferenceAmount(), value.getOpenedAt(), value.getClosedAt(),
                    movements.stream().map(Movement::from).toList());
        }
    }
}
