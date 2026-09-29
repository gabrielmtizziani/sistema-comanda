package com.goup.comandas.product.dto;

import com.goup.comandas.product.entity.ProductUnit;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductCreateRequest(
        @NotBlank @Size(max = 160) String name,
        @Size(max = 500) String description,
        @NotNull UUID categoryId,
        @Size(max = 80) String sku,
        @NotNull @DecimalMin("0.00") @Digits(integer = 13, fraction = 2) BigDecimal salePrice,
        @DecimalMin("0.00") @Digits(integer = 13, fraction = 2) BigDecimal costPrice,
        @NotNull ProductUnit unit,
        boolean trackStock,
        @DecimalMin("0") @Digits(integer = 12, fraction = 3) BigDecimal initialStock,
        @DecimalMin("0") @Digits(integer = 12, fraction = 3) BigDecimal minimumStock
) {}
