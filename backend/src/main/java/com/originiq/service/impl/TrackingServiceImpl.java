package com.originiq.service.impl;

import com.originiq.config.OriginIqProperties;
import com.originiq.exception.ApiException;
import com.originiq.model.dto.request.TrackingBatch;
import com.originiq.model.dto.response.TrackingResponse;
import com.originiq.model.enums.EventType;
import com.originiq.repository.TrackingRepository;
import com.originiq.service.*;
import com.originiq.strategy.TrafficSourceClassifier;
import com.originiq.util.UrlSanitizer;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.*;
import java.time.temporal.ChronoUnit;
import org.slf4j.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class TrackingServiceImpl implements TrackingService {
    private static final Logger log = LoggerFactory.getLogger(TrackingServiceImpl.class);
    private final WebsiteService websites;
    private final SubscriptionService subscriptions;
    private final TrackingRepository repository;
    private final TrafficSourceClassifier classifier;
    private final OriginIqProperties properties;
    private final Clock clock;
    private final MeterRegistry metrics;

    public TrackingServiceImpl(WebsiteService websites, SubscriptionService subscriptions, TrackingRepository repository,
                               TrafficSourceClassifier classifier, OriginIqProperties properties, Clock clock,
                               MeterRegistry metrics) {
        this.websites = websites;
        this.subscriptions = subscriptions;
        this.repository = repository;
        this.classifier = classifier;
        this.properties = properties;
        this.clock = clock;
        this.metrics = metrics;
    }

    @Override
    @Transactional
    public TrackingResponse ingest(TrackingBatch batch, String origin) {
        long started = System.nanoTime();
        var site = websites.requireTrackingOrigin(batch.siteId(), origin);
        subscriptions.requireActive(site.accountId());
        validate(batch);
        var acquisition = classifier.classify(batch.acquisition(), site.origin());
        repository.ensureSession(batch, acquisition, UrlSanitizer.page(batch.acquisition().landingPage()));
        int accepted = 0;
        for (var event : batch.events()) {
            if (!repository.claimEvent(batch, event.eventId())) continue;
            repository.observeSession(batch, event.timestamp());
            if (event.type() != EventType.SESSION_START) {
                repository.observePage(batch, event, UrlSanitizer.page(event.page()));
            }
            accepted++;
        }
        int acceptedCount = accepted;
        int duplicateCount = batch.events().size() - accepted;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                metrics.counter("originiq.tracking.events", "outcome", "accepted").increment(acceptedCount);
                metrics.counter("originiq.tracking.events", "outcome", "duplicate").increment(duplicateCount);
                metrics.timer("originiq.tracking.batch.duration").record(Duration.ofNanos(System.nanoTime() - started));
                log.atDebug().addKeyValue("siteId", batch.siteId()).addKeyValue("accepted", acceptedCount)
                        .addKeyValue("duplicates", duplicateCount).log("Tracking batch committed");
            }
        });
        return new TrackingResponse(acceptedCount, duplicateCount);
    }

    private void validate(TrackingBatch batch) {
        if (!batch.consent().analytics() || batch.events().size() > properties.tracking().maxEvents()) {
            throw ApiException.badRequest("Tracking consent and batch size are required.");
        }
        Instant now = clock.instant();
        Instant sessionStart = batch.acquisition().startedAt();
        // Allow late delivery without accepting unbounded history or future timestamps.
        if (sessionStart.isBefore(now.minus(7, ChronoUnit.DAYS)) || sessionStart.isAfter(now.plus(5, ChronoUnit.MINUTES))
                || sessionStart.getNano() % 1000000 != 0) {
            throw ApiException.badRequest("Invalid session start time; send UTC millisecond timestamps.");
        }
        UrlSanitizer.page(batch.acquisition().landingPage());
        for (var event : batch.events()) {
            UrlSanitizer.page(event.page());
            if (event.timestamp().isBefore(sessionStart) || event.timestamp().isAfter(now.plus(5, ChronoUnit.MINUTES))
                    || event.timestamp().isAfter(sessionStart.plus(24, ChronoUnit.HOURS))) {
                throw ApiException.badRequest("Invalid event time.");
            }
            if (event.type() == EventType.SESSION_START) {
                if (event.pageViewId() != null || event.activeDurationMs() != null
                        || !event.timestamp().equals(sessionStart) || !event.page().equals(batch.acquisition().landingPage())) {
                    throw ApiException.badRequest("Invalid session start event.");
                }
            } else {
                if (event.pageViewId() == null) throw ApiException.badRequest("Missing page view ID.");
                if (event.type() == EventType.PAGE_ENTER && event.activeDurationMs() != null
                        && event.activeDurationMs() != 0L) throw ApiException.badRequest("Page enter duration must be zero.");
                if (event.activeDurationMs() != null && event.activeDurationMs() > Duration.between(sessionStart, event.timestamp()).toMillis()) {
                    throw ApiException.badRequest("Active duration exceeds elapsed session time.");
                }
            }
        }
    }

    @Override
    @Transactional
    public int deleteExpiredSessions() {
        int deleted = repository.deleteExpiredSessions(clock.instant().minus(properties.tracking().retentionDays(), ChronoUnit.DAYS), 1000);
        if (deleted > 0) log.atInfo().addKeyValue("sessionsDeleted", deleted).log("Expired analytics removed");
        return deleted;
    }
}
