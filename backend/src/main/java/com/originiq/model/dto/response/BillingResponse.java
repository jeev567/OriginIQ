package com.originiq.model.dto.response;

import com.originiq.model.enums.SubscriptionStatus;
import java.time.Instant;

public record BillingResponse(
        SubscriptionStatus status, boolean trackingEnabled, Instant paidUntil, String message
) {}
