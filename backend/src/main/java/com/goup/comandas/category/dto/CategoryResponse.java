package com.goup.comandas.category.dto;

import com.goup.comandas.category.entity.Category;
import java.time.Instant;
import java.util.UUID;

public record CategoryResponse(UUID id, String name, int displayOrder, boolean active, Instant createdAt, Instant updatedAt) {
    public static CategoryResponse from(Category category) {
        return new CategoryResponse(category.getId(), category.getName(), category.getDisplayOrder(), category.isActive(), category.getCreatedAt(), category.getUpdatedAt());
    }
}
