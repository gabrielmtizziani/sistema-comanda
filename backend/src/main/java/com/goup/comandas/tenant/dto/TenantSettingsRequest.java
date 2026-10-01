package com.goup.comandas.tenant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TenantSettingsRequest(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 120) String tradeName,
        @Size(max = 18) String taxId,
        @Size(max = 25) String phone,
        @Size(max = 25) String whatsapp,
        @Size(max = 500) String address,
        @Size(max = 500) String logoUrl,
        @NotNull Integer printWidthMm,
        @NotNull Boolean requireOpenCash
) { }
