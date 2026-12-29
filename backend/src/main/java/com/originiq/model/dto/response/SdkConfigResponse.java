package com.originiq.model.dto.response;

import java.util.UUID;

public record SdkConfigResponse(
        UUID siteId, boolean trackingEnabled, int heartbeatIntervalSeconds,
        int flushIntervalSeconds, int maxBatchSize, int inactivityTimeoutMinutes
) {}
