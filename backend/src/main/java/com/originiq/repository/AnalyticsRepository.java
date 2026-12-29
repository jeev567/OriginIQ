package com.originiq.repository;

import com.originiq.model.dto.request.DateRange;
import com.originiq.model.dto.response.AnalyticsResponse.*;
import java.sql.*;
import java.time.Instant;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AnalyticsRepository {
    private static final String SCOPE = """
            with scoped as (
                select * from visitor_sessions where site_id = ? and started_at >= ? and started_at < ?
            )
            """;
    private static final String SESSION_FIELDS = """
            select s.session_id, s.visitor_id, s.source, s.medium, s.campaign, s.landing_page,
                (select p.path from page_views p where p.site_id = s.site_id and p.session_id = s.session_id
                    order by p.last_observed_at desc, p.page_view_id desc limit 1) as exit_page,
                s.started_at, s.last_observed_at, s.referrer,
                (extract(epoch from (s.last_observed_at - s.started_at)) * 1000)::bigint as duration_ms,
                (select count(*) from page_views p where p.site_id = s.site_id and p.session_id = s.session_id) as page_count
            """;
    private final JdbcTemplate jdbc;

    public AnalyticsRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public Overview overview(UUID siteId, DateRange range) {
        return jdbc.queryForObject(SCOPE + """
                select count(distinct visitor_id) as visitors, count(*) as sessions,
                    (select count(*) from page_views p join scoped s on p.site_id = s.site_id and p.session_id = s.session_id) as views,
                    coalesce(avg(extract(epoch from (last_observed_at - started_at)) * 1000), 0)::bigint as avg_ms
                from scoped
                """, (rs, n) -> new Overview(rs.getLong("visitors"), rs.getLong("sessions"),
                rs.getLong("views"), rs.getLong("avg_ms")), args(siteId, range));
    }

    public List<TrafficSource> sources(UUID siteId, DateRange range) {
        return jdbc.query(SCOPE + """
                select source, medium, campaign, count(distinct visitor_id) as visitors, count(*) as sessions,
                    coalesce(avg(extract(epoch from (last_observed_at - started_at)) * 1000), 0)::bigint as avg_ms
                from scoped group by source, medium, campaign
                order by sessions desc, source, medium, campaign limit 100
                """, (rs, n) -> new TrafficSource(rs.getString("source"), rs.getString("medium"), rs.getString("campaign"),
                rs.getLong("visitors"), rs.getLong("sessions"), rs.getLong("avg_ms")), args(siteId, range));
    }

    public List<PageMetric> pages(UUID siteId, DateRange range) {
        return jdbc.query(SCOPE + """
                , ranked as (
                    select p.*,
                        row_number() over(partition by p.site_id, p.session_id order by p.first_observed_at, p.page_view_id) first_rank,
                        row_number() over(partition by p.site_id, p.session_id order by p.last_observed_at desc, p.page_view_id desc) last_rank
                    from page_views p join scoped s on p.site_id = s.site_id and p.session_id = s.session_id
                )
                select path, count(*) as views, count(*) filter(where first_rank = 1) as entries,
                    count(*) filter(where last_rank = 1) as exits,
                    coalesce(avg(active_duration_ms), 0)::bigint as avg_ms
                from ranked group by path order by views desc, path limit 100
                """, (rs, n) -> new PageMetric(rs.getString("path"), rs.getLong("views"),
                rs.getLong("entries"), rs.getLong("exits"), rs.getLong("avg_ms")), args(siteId, range));
    }

    public List<DailyTraffic> traffic(UUID siteId, DateRange range) {
        return jdbc.query(SCOPE + """
                select (started_at at time zone 'UTC')::date as day,
                    count(*) as sessions, count(distinct visitor_id) as visitors
                from scoped group by day order by day
                """, (rs, n) -> new DailyTraffic(rs.getDate("day").toLocalDate(),
                rs.getLong("sessions"), rs.getLong("visitors")), args(siteId, range));
    }

    public List<SessionSummary> sessions(UUID siteId, DateRange range, int limit, int offset) {
        return jdbc.query(SCOPE + SESSION_FIELDS + """
                from scoped s order by s.started_at desc, s.session_id limit ? offset ?
                """, (rs, n) -> mapSummary(rs), siteId, Timestamp.from(range.start()), Timestamp.from(range.end()), limit, offset);
    }

    public Optional<SessionDetail> detail(UUID siteId, UUID sessionId) {
        record Header(SessionSummary session, String referrer) {}
        var header = jdbc.query(SESSION_FIELDS + """
                from visitor_sessions s where s.site_id = ? and s.session_id = ?
                """, (rs, n) -> new Header(mapSummary(rs), rs.getString("referrer")), siteId, sessionId).stream().findFirst();
        if (header.isEmpty()) return Optional.empty();
        var pages = jdbc.query("""
                select page_view_id, path, entered_at, exited_at, first_observed_at, last_observed_at, active_duration_ms,
                    (extract(epoch from (last_observed_at - first_observed_at)) * 1000)::bigint as duration_ms
                from page_views where site_id = ? and session_id = ?
                order by first_observed_at, page_view_id limit 501
                """, (rs, n) -> new PageJourney(rs.getObject("page_view_id", UUID.class), rs.getString("path"),
                time(rs, "entered_at"), time(rs, "exited_at"), time(rs, "first_observed_at"),
                time(rs, "last_observed_at"), rs.getLong("duration_ms"), rs.getLong("active_duration_ms"), rs.getTimestamp("exited_at") != null),
                siteId, sessionId);
        return Optional.of(new SessionDetail(header.get().session(), header.get().referrer(),
                List.copyOf(pages.subList(0, Math.min(500, pages.size()))), pages.size() > 500));
    }

    private SessionSummary mapSummary(ResultSet rs) throws SQLException {
        return new SessionSummary(rs.getObject("session_id", UUID.class), rs.getObject("visitor_id", UUID.class),
                rs.getString("source"), rs.getString("medium"), rs.getString("campaign"),
                rs.getString("landing_page"), rs.getString("exit_page"), time(rs, "started_at"),
                time(rs, "last_observed_at"), rs.getLong("duration_ms"), rs.getLong("page_count"));
    }

    private Instant time(ResultSet rs, String name) throws SQLException {
        var timestamp = rs.getTimestamp(name);
        return timestamp == null ? null : timestamp.toInstant();
    }

    private Object[] args(UUID siteId, DateRange range) {
        return new Object[]{siteId, Timestamp.from(range.start()), Timestamp.from(range.end())};
    }
}
