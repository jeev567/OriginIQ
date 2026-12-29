package com.originiq.service.impl;

import com.originiq.exception.ApiException;
import com.originiq.model.dto.request.DateRange;
import com.originiq.model.dto.response.AnalyticsResponse;
import com.originiq.model.dto.response.AnalyticsResponse.*;
import com.originiq.repository.AnalyticsRepository;
import com.originiq.service.*;
import java.time.*;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnalyticsServiceImpl implements AnalyticsService {
    private final WebsiteService websites;
    private final AnalyticsRepository analytics;
    private final Clock clock;

    public AnalyticsServiceImpl(WebsiteService websites, AnalyticsRepository analytics, Clock clock) {
        this.websites = websites;
        this.analytics = analytics;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public AnalyticsResponse overview(UUID accountId, UUID siteId, LocalDate from, LocalDate to) {
        websites.requireOwned(accountId, siteId);
        DateRange range = DateRange.resolve(from, to, clock);
        var byDate = analytics.traffic(siteId, range).stream()
                .collect(Collectors.toMap(DailyTraffic::date, Function.identity()));
        var traffic = range.from().datesUntil(range.to()).map(day -> byDate.getOrDefault(day, new DailyTraffic(day, 0, 0))).toList();
        return new AnalyticsResponse(false, range.from(), range.to(), analytics.overview(siteId, range),
                analytics.sources(siteId, range), analytics.pages(siteId, range), traffic);
    }

    @Override
    @Transactional(readOnly = true)
    public SessionPage sessions(UUID accountId, UUID siteId, LocalDate from, LocalDate to, int limit, int offset) {
        websites.requireOwned(accountId, siteId);
        if (limit < 1 || limit > 100 || offset < 0 || offset > 10000) throw ApiException.badRequest("Invalid pagination.");
        var rows = analytics.sessions(siteId, DateRange.resolve(from, to, clock), limit + 1, offset);
        return new SessionPage(List.copyOf(rows.subList(0, Math.min(limit, rows.size()))), limit, offset, rows.size() > limit);
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public SessionDetail detail(UUID accountId, UUID siteId, UUID sessionId) {
        websites.requireOwned(accountId, siteId);
        return analytics.detail(siteId, sessionId).orElseThrow(ApiException::notFound);
    }

    @Override
    public AnalyticsResponse demo() {
        return DemoAnalytics.create(clock);
    }

    @Override
    public SessionPage demoSessions() { return new SessionPage(List.of(DemoAnalytics.sampleSession(clock).session()), 25, 0, false); }

    @Override
    public SessionDetail demoDetail(UUID sessionId) {
        var sample = DemoAnalytics.sampleSession(clock);
        if (!sample.session().sessionId().equals(sessionId)) throw ApiException.notFound();
        return sample;
    }
}
