package com.goup.comandas.user.dto;

import jakarta.validation.constraints.NotNull;

public record StaffStatusRequest(@NotNull Boolean active) { }
