package com.goup.comandas.sale.dto;

import com.goup.comandas.sale.entity.Payment;
import com.goup.comandas.sale.entity.Sale;
import com.goup.comandas.sale.entity.SaleItem;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class SaleDto {
    private SaleDto() {}
    public record Cancel(@NotBlank @Size(max=500) String reason) {}
    public record Item(UUID productId, String productName, BigDecimal unitPrice, BigDecimal quantity, BigDecimal subtotal) {
        public static Item from(SaleItem item) {
            return new Item(item.getProductId(), item.getProductNameSnapshot(), item.getUnitPrice(),
                    item.getQuantity(), item.getSubtotal());
        }
    }
    public record Paid(String method, BigDecimal amount, BigDecimal receivedAmount, BigDecimal changeAmount) {
        public static Paid from(Payment payment) {
            return new Paid(payment.getMethod().name(), payment.getAmount(), payment.getReceivedAmount(), payment.getChangeAmount());
        }
    }
    public record Summary(UUID id, long number, UUID tabId, long tabNumber, String customerName, Integer tableNumber,
                          String createdByName, String status, BigDecimal total, Instant createdAt, List<String> paymentMethods) {
        public static Summary from(Sale sale, List<Payment> payments) {
            return new Summary(sale.getId(), sale.getNumber(), sale.getTabId(), sale.getTabNumber(),
                    sale.getCustomerName(), sale.getTableNumber(), sale.getCreatedByName(), sale.getStatus(),
                    sale.getTotal(), sale.getCreatedAt(), payments.stream().map(p -> p.getMethod().name()).distinct().toList());
        }
    }
    public record Detail(UUID id, long number, UUID tabId, long tabNumber, String customerName, Integer tableNumber,
                         String createdByName, String status, BigDecimal subtotal, BigDecimal discountAmount,
                         BigDecimal total, Instant createdAt, Instant cancelledAt, String cancelReason,
                         List<Item> items, List<Paid> payments) {
        public static Detail from(Sale sale, List<SaleItem> items, List<Payment> payments) {
            return new Detail(sale.getId(), sale.getNumber(), sale.getTabId(), sale.getTabNumber(),
                    sale.getCustomerName(), sale.getTableNumber(), sale.getCreatedByName(), sale.getStatus(),
                    sale.getSubtotal(), sale.getDiscountAmount(), sale.getTotal(), sale.getCreatedAt(),
                    sale.getCancelledAt(), sale.getCancelReason(), items.stream().map(Item::from).toList(),
                    payments.stream().map(Paid::from).toList());
        }
    }
    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {}
}
