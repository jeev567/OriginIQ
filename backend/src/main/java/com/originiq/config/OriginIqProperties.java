package com.originiq.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

@Validated
@ConfigurationProperties("originiq")
public record OriginIqProperties(
        @NotBlank String dashboardOrigin,
        @NotBlank String sdkBaseUrl,
        @NotNull @Valid Tracking tracking
) {
    public record Tracking(
            @Min(5) @Max(300) int heartbeatSeconds,
            @Min(1) @Max(60) int flushSeconds,
            @Min(1) @Max(100) int maxEvents,
            @Min(1024) @Max(65536) int maxBytes,
            @Min(5) @Max(120) int inactivityMinutes,
            @Min(7) @Max(365) int retentionDays
    ) {}
}
