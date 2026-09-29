package com.goup.comandas.product.dto;

import org.springframework.data.domain.Page;
import com.goup.comandas.product.entity.Product;
import java.util.List;

public record ProductPageResponse(List<ProductResponse> content, int page, int size,
                                  long totalElements, int totalPages) {
    public static ProductPageResponse from(Page<Product> page) {
        return new ProductPageResponse(page.getContent().stream().map(ProductResponse::from).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
