package com.originiq.service.impl;

import com.originiq.exception.ApiException;
import com.originiq.model.dto.response.BillingResponse;
import com.originiq.model.enums.SubscriptionStatus;
import com.originiq.repository.SubscriptionRepository;
import com.originiq.service.SubscriptionService;
import java.time.Clock;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SubscriptionServiceImpl implements SubscriptionService {
    private final SubscriptionRepository subscriptions;
    private final Clock clock;

    public SubscriptionServiceImpl(SubscriptionRepository subscriptions, Clock clock) {
        this.subscriptions = subscriptions;
        this.clock = clock;
    }

    @Override
    public BillingResponse billing(UUID accountId) {
        var subscription = subscriptions.get(accountId);
        var status = subscription.effectiveStatus(clock.instant());
        boolean enabled = status == SubscriptionStatus.ACTIVE;
        String message = enabled ? "Live tracking is active."
                : status == SubscriptionStatus.DEMO ? "Explore demo analytics. Subscribe to enable live tracking."
                : "Tracking paused. Subscription payment required.";
        return new BillingResponse(status, enabled, subscription.paidUntil(), message);
    }

    @Override
    public boolean trackingEnabled(UUID accountId) {
        return subscriptions.get(accountId).trackingEnabled(clock.instant());
    }

    @Override
    @Transactional
    public void requireActive(UUID accountId) {
        if (!subscriptions.lockForTracking(accountId).trackingEnabled(clock.instant())) {
            throw new ApiException(HttpStatus.PAYMENT_REQUIRED, "TRACKING_PAUSED", "Tracking is not enabled.");
        }
    }
}
