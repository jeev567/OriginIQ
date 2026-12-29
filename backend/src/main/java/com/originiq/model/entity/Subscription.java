package com.originiq.model.entity;

import com.originiq.model.enums.SubscriptionStatus;
import java.time.Instant;

public record Subscription(SubscriptionStatus status, Instant paidUntil) {
    public SubscriptionStatus effectiveStatus(Instant now) {
        return status == SubscriptionStatus.ACTIVE && (paidUntil == null || !paidUntil.isAfter(now))
                ? SubscriptionStatus.EXPIRED : status;
    }

    public boolean trackingEnabled(Instant now) {
        return effectiveStatus(now) == SubscriptionStatus.ACTIVE;
    }
}
