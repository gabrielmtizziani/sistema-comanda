package com.goup.comandas.product.dto;

import com.goup.comandas.product.entity.Product;
import com.goup.comandas.product.entity.ProductUnit;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProductResponse(UUID id, String name, String description, UUID categoryId,
                              String categoryName, String sku, BigDecimal salePrice, BigDecimal costPrice,
                              ProductUnit unit, boolean trackStock, BigDecimal stockQuantity,
                              BigDecimal minimumStock, boolean active, Instant createdAt, Instant updatedAt) {
    public static ProductResponse from(Product product) {
        return new ProductResponse(product.getId(), product.getName(), product.getDescription(),
                product.getCategory().getId(), product.getCategory().getName(), product.getSku(),
                product.getSalePrice(), product.getCostPrice(), product.getUnit(), product.isTrackStock(),
                product.getStockQuantity(), product.getMinimumStock(), product.isActive(),
                product.getCreatedAt(), product.getUpdatedAt());
    }
}
