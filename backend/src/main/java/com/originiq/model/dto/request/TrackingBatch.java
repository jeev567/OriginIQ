package com.originiq.model.dto.request;

import com.originiq.model.enums.EventType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record TrackingBatch(
        @NotBlank @Pattern(regexp = "1\\.0") String schemaVersion,
        @NotNull UUID siteId,
        @NotNull UUID visitorId,
        @NotNull UUID sessionId,
        @NotNull UUID batchId,
        @NotNull @Valid Consent consent,
        @NotNull @Valid Acquisition acquisition,
        @NotEmpty @Size(max = 100) List<@NotNull @Valid Event> events
) {
    public record Consent(@AssertTrue boolean analytics) {}

    public record Acquisition(
            @NotNull Instant startedAt,
            @NotBlank @Size(max = 1024) String landingPage,
            @Size(max = 512) String referrer,
            @Size(max = 100) String utmSource,
            @Size(max = 100) String utmMedium,
            @Size(max = 128) String utmCampaign
    ) {}

    public record Event(
            @NotNull UUID eventId,
            UUID pageViewId,
            @NotNull EventType type,
            @NotBlank @Size(max = 1024) String page,
            @NotNull Instant timestamp,
            @Min(0) @Max(86400000) Long activeDurationMs
    ) {}
}
