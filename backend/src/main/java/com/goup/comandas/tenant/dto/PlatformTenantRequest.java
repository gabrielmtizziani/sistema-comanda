package com.goup.comandas.tenant.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PlatformTenantRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Pattern(regexp = "[a-z0-9]+(?:-[a-z0-9]+)*") @Size(min = 3, max = 80) String slug,
        @NotBlank @Size(max = 120) String adminName,
        @NotBlank @Email @Size(max = 180) String adminEmail,
        @NotBlank @Size(min = 12, max = 72) String adminPassword
) { }
