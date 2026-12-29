package com.originiq.repository;

import com.originiq.exception.ApiException;
import com.originiq.model.dto.request.TrackingBatch;
import com.originiq.model.enums.EventType;
import com.originiq.strategy.TrafficSourceClassifier.Source;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class TrackingRepository {
    private final JdbcTemplate jdbc;

    public TrackingRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public void ensureSession(TrackingBatch batch, Source source, String landingPage) {
        var start = Timestamp.from(batch.acquisition().startedAt());
        jdbc.update("""
                insert into visitor_sessions(site_id, session_id, visitor_id, started_at, last_observed_at,
                    landing_page, referrer, source, medium, campaign) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                on conflict(site_id, session_id) do nothing
                """, batch.siteId(), batch.sessionId(), batch.visitorId(), start, start, landingPage,
                source.referrer(), source.source(), source.medium(), source.campaign());
        // Serialize updates to one session, preserving original acquisition data across retries.
        var session = jdbc.queryForObject("""
                select visitor_id, started_at from visitor_sessions
                where site_id = ? and session_id = ? for update
                """, (rs, n) -> new SessionIdentity(rs.getObject("visitor_id", UUID.class),
                rs.getTimestamp("started_at").toInstant()), batch.siteId(), batch.sessionId());
        if (session == null || !session.visitorId().equals(batch.visitorId())
                || !session.startedAt().equals(batch.acquisition().startedAt().truncatedTo(java.time.temporal.ChronoUnit.MICROS))) {
            throw ApiException.badRequest("Conflicting session identity or start time.");
        }
    }

    public boolean claimEvent(TrackingBatch batch, UUID eventId) {
        boolean inserted = jdbc.update("""
                insert into tracking_events(site_id, event_id, session_id) values (?, ?, ?)
                on conflict(site_id, event_id) do nothing
                """, batch.siteId(), eventId, batch.sessionId()) == 1;
        if (!inserted) {
            UUID owner = jdbc.queryForObject("select session_id from tracking_events where site_id = ? and event_id = ?",
                    UUID.class, batch.siteId(), eventId);
            if (!batch.sessionId().equals(owner)) throw ApiException.badRequest("Conflicting event identity.");
        }
        return inserted;
    }

    public void observeSession(TrackingBatch batch, Instant observedAt) {
        jdbc.update("""
                update visitor_sessions set last_observed_at = greatest(last_observed_at, ?)
                where site_id = ? and session_id = ?
                """, Timestamp.from(observedAt), batch.siteId(), batch.sessionId());
    }

    public void observePage(TrackingBatch batch, TrackingBatch.Event event, String path) {
        var time = Timestamp.from(event.timestamp());
        Timestamp enter = event.type() == EventType.PAGE_ENTER ? time : null;
        Timestamp exit = event.type() == EventType.PAGE_EXIT ? time : null;
        long active = event.activeDurationMs() == null ? 0L : event.activeDurationMs();
        int updated = jdbc.update("""
                insert into page_views(site_id, session_id, page_view_id, path, first_observed_at,
                    last_observed_at, entered_at, exited_at, active_duration_ms)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                on conflict(site_id, session_id, page_view_id) do update set
                    first_observed_at = least(page_views.first_observed_at, excluded.first_observed_at),
                    last_observed_at = greatest(page_views.last_observed_at, excluded.last_observed_at),
                    entered_at = least(page_views.entered_at, excluded.entered_at),
                    exited_at = greatest(page_views.exited_at, excluded.exited_at),
                    active_duration_ms = greatest(page_views.active_duration_ms, excluded.active_duration_ms)
                where page_views.path = excluded.path
                """, batch.siteId(), batch.sessionId(), event.pageViewId(), path, time, time, enter, exit, active);
        if (updated != 1) {
            throw ApiException.badRequest("A page view ID cannot be reused for a different path.");
        }
    }

    public int deleteExpiredSessions(Instant cutoff, int limit) {
        return jdbc.update("""
                delete from visitor_sessions s using (
                    select site_id, session_id from visitor_sessions where last_observed_at < ?
                    order by last_observed_at limit ? for update skip locked
                ) expired
                where s.site_id = expired.site_id and s.session_id = expired.session_id
                """, Timestamp.from(cutoff), limit);
    }

    private record SessionIdentity(UUID visitorId, Instant startedAt) {}
}
