package com.goup.comandas.report.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ReportDto {
    private ReportDto() {}
    public record LowStock(UUID productId, String name, BigDecimal quantity, BigDecimal minimumStock) {}
    public record RecentTab(UUID id, long number, Integer tableNumber, String customerName,
                            String status, BigDecimal total, Instant openedAt) {}
    public record Dashboard(long openTabs, BigDecimal salesToday, Long ordersToday, BigDecimal averageTicket,
                            List<LowStock> lowStockProducts, List<RecentTab> recentTabs,
                            Map<String,BigDecimal> paymentSummary) {}
    public record DailySale(LocalDate date, long orders, BigDecimal revenue) {}
    public record SalesSummary(LocalDate from, LocalDate to, long orders, BigDecimal revenue,
                               BigDecimal averageTicket, List<DailySale> daily) {}
    public record TopProduct(UUID productId, String name, BigDecimal quantity, BigDecimal revenue) {}
    public record TopProducts(LocalDate from, LocalDate to, List<TopProduct> products) {}
    public record PaymentMethodTotal(String method, BigDecimal amount, BigDecimal percentage) {}
    public record PaymentMethods(LocalDate from, LocalDate to, BigDecimal total, List<PaymentMethodTotal> methods) {}
}
