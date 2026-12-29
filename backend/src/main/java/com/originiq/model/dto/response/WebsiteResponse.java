package com.originiq.model.dto.response;

import java.time.Instant;
import java.util.UUID;

public record WebsiteResponse(
        UUID siteId, String origin, Instant createdAt, boolean trackingEnabled, String installationScript
) {}
