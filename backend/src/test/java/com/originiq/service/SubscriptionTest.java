package com.originiq.service;

import com.originiq.model.entity.Subscription;
import com.originiq.model.enums.SubscriptionStatus;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class SubscriptionTest {
    @Test
    void requiresActiveStatusAndUnexpiredPaidPeriod() {
        var now = Instant.parse("2026-01-01T00:00:00Z");
        assertThat(new Subscription(SubscriptionStatus.ACTIVE, now.plusSeconds(1)).trackingEnabled(now)).isTrue();
        assertThat(new Subscription(SubscriptionStatus.ACTIVE, now).effectiveStatus(now)).isEqualTo(SubscriptionStatus.EXPIRED);
        assertThat(new Subscription(SubscriptionStatus.ACTIVE, null).trackingEnabled(now)).isFalse();
        assertThat(new Subscription(SubscriptionStatus.PAST_DUE, now.plusSeconds(100)).trackingEnabled(now)).isFalse();
    }
}
