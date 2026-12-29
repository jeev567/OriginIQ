package com.originiq.service;

import com.originiq.exception.ApiException;
import com.originiq.model.dto.request.DateRange;
import java.time.*;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class DateRangeTest {
    private final Clock clock = Clock.fixed(Instant.parse("2026-01-20T12:00:00Z"), ZoneOffset.UTC);

    @Test
    void defaultRangeUsesThirtyUtcDays() {
        var range = DateRange.resolve(null, null, clock);
        assertThat(range.to()).isEqualTo(LocalDate.of(2026, 1, 21));
        assertThat(range.from()).isEqualTo(LocalDate.of(2025, 12, 22));
    }

    @Test
    void invalidRangeIsRejected() {
        assertThatThrownBy(() -> DateRange.resolve(LocalDate.of(2025, 1, 1), null, clock))
                .isInstanceOf(ApiException.class);
    }
}
