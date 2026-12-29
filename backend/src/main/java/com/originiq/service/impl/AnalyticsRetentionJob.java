package com.originiq.service.impl;

import com.originiq.service.TrackingService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class AnalyticsRetentionJob {
    private final TrackingService tracking;

    public AnalyticsRetentionJob(TrackingService tracking) { this.tracking = tracking; }

    // Bounded transactions; multiple replicas can safely claim disjoint rows.
    @Scheduled(fixedDelayString = "${RETENTION_JOB_INTERVAL_MS:60000}", initialDelayString = "60000")
    public void purgeExpiredAnalytics() {
        tracking.deleteExpiredSessions();
    }
}
