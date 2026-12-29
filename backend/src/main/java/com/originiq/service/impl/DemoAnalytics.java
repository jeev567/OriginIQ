package com.originiq.service.impl;

import com.originiq.model.dto.response.AnalyticsResponse;
import com.originiq.model.dto.response.AnalyticsResponse.*;
import java.time.*;
import java.util.*;

final class DemoAnalytics {
    private DemoAnalytics() {}

    static AnalyticsResponse create(Clock clock) {
        LocalDate end = LocalDate.now(clock).plusDays(1);
        LocalDate start = end.minusDays(30);
        var sources = List.of(
                new TrafficSource("google", "cpc", "summer-sale", 6000, 6000, 270000),
                new TrafficSource("google", "organic_or_unknown", null, 4000, 4000, 240000),
                new TrafficSource("direct/unknown", "unknown", null, 1250, 1250, 120000),
                new TrafficSource("instagram", "social_or_unknown", null, 800, 800, 135000),
                new TrafficSource("facebook", "social_or_unknown", null, 300, 300, 105000),
                new TrafficSource("linkedin", "social_or_unknown", null, 80, 80, 380000),
                new TrafficSource("tiktok", "social_or_unknown", null, 20, 20, 25000));
        var pages = List.of(
                new PageMetric("/", 12450, 8000, 2000, 42000),
                new PageMetric("/features", 9500, 1000, 2500, 85000),
                new PageMetric("/pricing", 8300, 2000, 5800, 120000),
                new PageMetric("/contact", 2000, 1000, 1000, 60000),
                new PageMetric("/blog", 1700, 450, 1150, 55000));
        long sessions = sources.stream().mapToLong(TrafficSource::sessions).sum();
        long views = pages.stream().mapToLong(PageMetric::pageViews).sum();
        long avg = sources.stream().mapToLong(s -> s.sessions() * s.averageSessionDurationMs()).sum() / sessions;
        var traffic = new ArrayList<DailyTraffic>();
        long remaining = sessions;
        for (int i = 0; i < 30; i++) {
            long count = i == 29 ? remaining : sessions / 30 + (i % 5 - 2) * 30;
            remaining -= count;
            traffic.add(new DailyTraffic(start.plusDays(i), count, count));
        }
        return new AnalyticsResponse(true, start, end, new Overview(sessions, sessions, views, avg), sources, pages, traffic);
    }

    static SessionDetail sampleSession(Clock clock) {
        Instant start = LocalDate.now(clock).atStartOfDay(ZoneOffset.UTC).toInstant().minusSeconds(3600);
        UUID sessionId = UUID.fromString("00000000-0000-4000-8000-000000000001");
        UUID visitorId = UUID.fromString("00000000-0000-4000-8000-000000000002");
        Instant middle = start.plusSeconds(80), end = start.plusSeconds(270);
        var session = new SessionSummary(sessionId, visitorId, "google", "cpc", "summer-sale", "/", "/pricing",
                start, end, 270000, 2);
        var pages = List.of(
                new PageJourney(UUID.fromString("00000000-0000-4000-8000-000000000003"), "/", start, middle,
                        start, middle, 80000, 75000, true),
                new PageJourney(UUID.fromString("00000000-0000-4000-8000-000000000004"), "/pricing", middle, end,
                        middle, end, 190000, 180000, true));
        return new SessionDetail(session, "https://google.com", pages, false);
    }
}
