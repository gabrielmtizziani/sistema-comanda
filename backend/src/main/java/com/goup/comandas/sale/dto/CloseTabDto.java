package com.goup.comandas.sale.dto;

import com.goup.comandas.sale.entity.Payment;
import com.goup.comandas.sale.entity.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class CloseTabDto {
    private CloseTabDto() {}
    public record Tender(@NotNull PaymentMethod method,
                         @NotNull @DecimalMin("0.01") @Digits(integer=13,fraction=2) BigDecimal amount,
                         @DecimalMin("0") @Digits(integer=13,fraction=2) BigDecimal receivedAmount) {}
    public record Request(@NotNull @Size(max = 10) List<@NotNull @Valid Tender> payments) {}
    public record Paid(PaymentMethod method, BigDecimal amount, BigDecimal receivedAmount, BigDecimal changeAmount) {
        public static Paid from(Payment value) {
            return new Paid(value.getMethod(), value.getAmount(), value.getReceivedAmount(), value.getChangeAmount());
        }
    }
    public record Response(UUID saleId, long saleNumber, UUID tabId, long tabNumber, BigDecimal subtotal,
                           BigDecimal discount, BigDecimal total, List<Paid> payments, Instant closedAt) {}
}
