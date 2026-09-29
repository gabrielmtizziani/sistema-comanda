package com.goup.comandas.shared.service;

import com.goup.comandas.shared.exception.BusinessException;
import org.springframework.http.HttpStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

public record DateWindow(LocalDate from, LocalDate to, Instant start, Instant endExclusive) {
    public static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    public static DateWindow of(LocalDate from, LocalDate to, int defaultDays) {
        LocalDate today = LocalDate.now(ZONE);
        LocalDate end = to == null ? today : to;
        LocalDate start = from == null ? end.minusDays(defaultDays - 1L) : from;
        if (start.isAfter(end) || ChronoUnit.DAYS.between(start, end) > 366)
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_DATE_RANGE", "Período inválido; use até 366 dias.");
        return new DateWindow(start, end, start.atStartOfDay(ZONE).toInstant(),
                end.plusDays(1).atStartOfDay(ZONE).toInstant());
    }
}
