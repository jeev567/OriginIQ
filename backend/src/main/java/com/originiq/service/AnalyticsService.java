package com.originiq.service;

import com.originiq.model.dto.response.AnalyticsResponse;
import com.originiq.model.dto.response.AnalyticsResponse.*;
import java.time.LocalDate;
import java.util.UUID;

public interface AnalyticsService {
    AnalyticsResponse overview(UUID accountId, UUID siteId, LocalDate from, LocalDate to);
    SessionPage sessions(UUID accountId, UUID siteId, LocalDate from, LocalDate to, int limit, int offset);
    SessionDetail detail(UUID accountId, UUID siteId, UUID sessionId);
    AnalyticsResponse demo();
    SessionPage demoSessions();
    SessionDetail demoDetail(UUID sessionId);
}
