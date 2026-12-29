package com.originiq.model.dto.request;

import com.originiq.exception.ApiException;
import java.time.*;
import java.time.temporal.ChronoUnit;

public record DateRange(LocalDate from, LocalDate to) {
    public static DateRange resolve(LocalDate from, LocalDate to, Clock clock) {
        LocalDate end = to == null ? LocalDate.now(clock).plusDays(1) : to;
        LocalDate start = from == null ? end.minusDays(30) : from;
        long days = ChronoUnit.DAYS.between(start, end);
        if (days < 1 || days > 90 || end.isAfter(LocalDate.now(clock).plusDays(1))) {
            throw ApiException.badRequest("Date range must be 1–90 days with an exclusive end date, no later than tomorrow UTC.");
        }
        return new DateRange(start, end);
    }

    public Instant start() { return from.atStartOfDay(ZoneOffset.UTC).toInstant(); }
    public Instant end() { return to.atStartOfDay(ZoneOffset.UTC).toInstant(); }
}
