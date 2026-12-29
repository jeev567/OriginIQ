package com.originiq.service;

import com.originiq.model.dto.response.BillingResponse;
import java.util.UUID;

public interface SubscriptionService {
    BillingResponse billing(UUID accountId);
    boolean trackingEnabled(UUID accountId);
    void requireActive(UUID accountId);
}
