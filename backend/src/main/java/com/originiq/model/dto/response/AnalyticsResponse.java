package com.originiq.model.dto.response;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record AnalyticsResponse(
        boolean demo, LocalDate from, LocalDate to, Overview overview,
        List<TrafficSource> sources, List<PageMetric> pages, List<DailyTraffic> traffic
) {
    public record Overview(long uniqueVisitors, long sessions, long pageViews, long averageSessionDurationMs) {}
    public record TrafficSource(String source, String medium, String campaign, long uniqueVisitors,
                                long sessions, long averageSessionDurationMs) {}
    public record PageMetric(String path, long pageViews, long entries, long exits, long averageActiveDurationMs) {}
    public record DailyTraffic(LocalDate date, long sessions, long uniqueVisitors) {}

    public record SessionSummary(UUID sessionId, UUID visitorId, String source, String medium, String campaign,
                                 String landingPage, String exitPage, Instant startedAt, Instant lastObservedAt,
                                 long durationMs, long pageViews) {}
    public record PageJourney(UUID pageViewId, String path, Instant enteredAt, Instant exitedAt,
                              Instant firstObservedAt, Instant lastObservedAt, long durationMs,
                              long activeDurationMs, boolean exitObserved) {}
    public record SessionDetail(SessionSummary session, String referrer, List<PageJourney> pages, boolean truncated) {}
    public record SessionPage(List<SessionSummary> items, int limit, int offset, boolean hasMore) {}
}
