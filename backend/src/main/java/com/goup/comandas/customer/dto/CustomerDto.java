package com.goup.comandas.customer.dto;

import com.goup.comandas.customer.entity.Customer;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class CustomerDto {
    private CustomerDto() {}
    public record Request(@NotBlank @Size(max = 160) String name, @Size(max = 30) String phone,
                          @Size(max = 20) String cpf, @Size(max = 1000) String notes) {}
    public record Status(@NotNull Boolean active) {}
    public record Response(UUID id, String name, String phone, String cpf, String notes,
                           boolean active, Instant createdAt, Instant updatedAt) {
        public static Response from(Customer customer) {
            return new Response(customer.getId(), customer.getName(), customer.getPhone(), customer.getCpf(),
                    customer.getNotes(), customer.isActive(), customer.getCreatedAt(), customer.getUpdatedAt());
        }
    }
}
