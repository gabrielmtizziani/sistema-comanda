package com.goup.comandas.cash.dto;

import com.goup.comandas.cash.entity.CashMovement;
import com.goup.comandas.cash.entity.CashRegister;
import com.goup.comandas.sale.entity.PaymentMethod;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.Arrays;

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
    public record PaymentLine(String method, BigDecimal sales, BigDecimal refunds, BigDecimal net) {}
    public record PaymentSummary(List<PaymentLine> methods, BigDecimal sales, BigDecimal refunds, BigDecimal net) {
        public static PaymentSummary from(List<CashMovement> movements) {
            List<PaymentLine> lines = Arrays.stream(PaymentMethod.values()).map(method -> {
                BigDecimal sales = total(movements, method.name(), "SALE");
                BigDecimal refunds = total(movements, method.name(), "REFUND");
                return new PaymentLine(method.name(), sales, refunds, sales.subtract(refunds));
            }).toList();
            return new PaymentSummary(lines, sum(lines.stream().map(PaymentLine::sales).toList()),
                    sum(lines.stream().map(PaymentLine::refunds).toList()),
                    sum(lines.stream().map(PaymentLine::net).toList()));
        }
        private static BigDecimal total(List<CashMovement> movements, String method, String type) {
            return sum(movements.stream().filter(movement -> type.equals(movement.getType())
                    && method.equals(movement.getPaymentMethod())).map(CashMovement::getAmount).toList());
        }
        private static BigDecimal sum(List<BigDecimal> values) {
            return values.stream().reduce(new BigDecimal("0.00"), BigDecimal::add);
        }
    }
    public record Register(UUID id, String status, BigDecimal openingAmount, BigDecimal expectedAmount,
                           BigDecimal countedAmount, BigDecimal differenceAmount, Instant openedAt,
                           Instant closedAt, List<Movement> movements, PaymentSummary paymentSummary) {
        public static Register from(CashRegister value, List<CashMovement> movements) {
            return new Register(value.getId(), value.getStatus(), value.getOpeningAmount(), value.getExpectedAmount(),
                    value.getCountedAmount(), value.getDifferenceAmount(), value.getOpenedAt(), value.getClosedAt(),
                    movements.stream().map(Movement::from).toList(), PaymentSummary.from(movements));
        }
        public static Register withoutDetails(CashRegister value) {
            return new Register(value.getId(), value.getStatus(), value.getOpeningAmount(), value.getExpectedAmount(),
                    value.getCountedAmount(), value.getDifferenceAmount(), value.getOpenedAt(), value.getClosedAt(),
                    List.of(), null);
        }
    }
}
