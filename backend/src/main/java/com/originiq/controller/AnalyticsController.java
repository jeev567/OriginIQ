package com.originiq.controller;

import com.originiq.model.dto.response.AnalyticsResponse;
import com.originiq.model.dto.response.AnalyticsResponse.*;
import com.originiq.service.*;
import java.security.Principal;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class AnalyticsController {
    private final AccountService accounts;
    private final AnalyticsService analytics;

    public AnalyticsController(AccountService accounts, AnalyticsService analytics) {
        this.accounts = accounts;
        this.analytics = analytics;
    }

    @GetMapping("/analytics/demo")
    public AnalyticsResponse demo() { return analytics.demo(); }

    @GetMapping("/analytics/demo/sessions")
    public SessionPage demoSessions() { return analytics.demoSessions(); }

    @GetMapping("/analytics/demo/sessions/{sessionId}")
    public SessionDetail demoDetail(@PathVariable UUID sessionId) { return analytics.demoDetail(sessionId); }

    @GetMapping("/websites/{siteId}/analytics")
    public AnalyticsResponse overview(Principal principal, @PathVariable UUID siteId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return analytics.overview(accounts.accountId(principal.getName()), siteId, from, to);
    }

    @GetMapping("/websites/{siteId}/sessions")
    public SessionPage sessions(Principal principal, @PathVariable UUID siteId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "25") int limit, @RequestParam(defaultValue = "0") int offset) {
        return analytics.sessions(accounts.accountId(principal.getName()), siteId, from, to, limit, offset);
    }

    @GetMapping("/websites/{siteId}/sessions/{sessionId}")
    public SessionDetail detail(Principal principal, @PathVariable UUID siteId, @PathVariable UUID sessionId) {
        return analytics.detail(accounts.accountId(principal.getName()), siteId, sessionId);
    }
}
