package com.goup.comandas.tenant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PlatformPasswordRequest(@NotBlank @Size(min = 12, max = 72) String password) { }
