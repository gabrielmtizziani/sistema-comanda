package com.goup.comandas.tab.dto;

import com.goup.comandas.tab.entity.*;
import jakarta.validation.constraints.*;
import org.springframework.data.domain.Page;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class TabDto {
    private TabDto() {}
    public record Create(UUID customerId, UUID tableId, @Size(max = 1500) String notes) {}
    public record AddItem(@NotNull UUID productId, @NotNull @DecimalMin("0.001") @Digits(integer = 12, fraction = 3) BigDecimal quantity,
                          @Size(max = 1000) String notes) {}
    public record UpdateItem(@NotNull @DecimalMin("0.001") @Digits(integer = 12, fraction = 3) BigDecimal quantity,
                             @Size(max = 1000) String notes) {}
    public record Cancel(@NotBlank @Size(max = 500) String reason) {}
    public record Discount(DiscountType type, @DecimalMin("0") @Digits(integer = 13, fraction = 2) BigDecimal value,
                           @Size(max = 500) String reason) {}
    public record Transfer(UUID tableId) {}
    public record Item(UUID id, UUID productId, String productNameSnapshot, BigDecimal unitPrice,
                       BigDecimal quantity, BigDecimal subtotal, String notes, TabItemStatus status,
                       Instant createdAt, Instant cancelledAt, String cancelReason) {
        public static Item from(TabItem item) {
            return new Item(item.getId(), item.getProductId(), item.getProductNameSnapshot(), item.getUnitPrice(),
                    item.getQuantity(), item.getSubtotal(), item.getNotes(), item.getStatus(), item.getCreatedAt(),
                    item.getCancelledAt(), item.getCancelReason());
        }
    }
    public record Response(UUID id, long number, UUID customerId, String customerName, UUID tableId,
                           Integer tableNumber, TabStatus status, BigDecimal subtotal, DiscountType discountType,
                           BigDecimal discountValue, BigDecimal discountAmount, String discountReason, BigDecimal total,
                           String notes, Instant openedAt, Instant cancelledAt, String cancelReason,
                           List<Item> items) {
        public static Response from(Tab tab, List<TabItem> items) {
            return new Response(tab.getId(), tab.getNumber(), tab.getCustomer() == null ? null : tab.getCustomer().getId(),
                    tab.getCustomer() == null ? null : tab.getCustomer().getName(),
                    tab.getRestaurantTable() == null ? null : tab.getRestaurantTable().getId(),
                    tab.getRestaurantTable() == null ? null : tab.getRestaurantTable().getNumber(),
                    tab.getStatus(), tab.getSubtotal(), tab.getDiscountType(), tab.getDiscountValue(),
                    tab.getDiscountAmount(), tab.getDiscountReason(), tab.getTotal(), tab.getNotes(),
                    tab.getOpenedAt(), tab.getCancelledAt(), tab.getCancelReason(), items.stream().map(Item::from).toList());
        }
        public static Response summary(Tab tab) { return from(tab, List.of()); }
    }
    public record PageResponse(List<Response> content, int page, int size, long totalElements, int totalPages) {
        public static PageResponse from(Page<Tab> tabs) {
            return new PageResponse(tabs.getContent().stream().map(Response::summary).toList(),
                    tabs.getNumber(), tabs.getSize(), tabs.getTotalElements(), tabs.getTotalPages());
        }
    }
}
