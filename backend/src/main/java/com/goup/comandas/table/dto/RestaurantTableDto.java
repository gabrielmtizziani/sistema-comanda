package com.goup.comandas.table.dto;

import com.goup.comandas.table.entity.RestaurantTable;
import com.goup.comandas.table.entity.TableStatus;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.UUID;

public final class RestaurantTableDto {
    private RestaurantTableDto() {}
    public record Request(@Min(1) int number, @Size(max = 80) String name) {}
    public record Status(@NotNull TableStatus status) {}
    public record Response(UUID id, int number, String name, TableStatus status, boolean active,
                           Instant createdAt, Instant updatedAt) {
        public static Response from(RestaurantTable table) {
            return new Response(table.getId(), table.getNumber(), table.getName(), table.getStatus(),
                    table.isActive(), table.getCreatedAt(), table.getUpdatedAt());
        }
    }
}
