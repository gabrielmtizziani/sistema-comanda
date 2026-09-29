package com.goup.comandas.tenant.dto;

import jakarta.validation.constraints.NotNull;

public record PlatformStatusRequest(@NotNull Boolean active) { }
