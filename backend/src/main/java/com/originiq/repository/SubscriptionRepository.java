package com.originiq.repository;

import com.originiq.exception.ApiException;
import com.originiq.model.entity.Subscription;
import com.originiq.model.enums.SubscriptionStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class SubscriptionRepository {
    private final JdbcTemplate jdbc;

    public SubscriptionRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public void createDemo(UUID accountId) {
        jdbc.update("insert into subscriptions(account_id, status) values (?, 'DEMO')", accountId);
    }

    public Subscription get(UUID accountId) {
        return find(accountId, false);
    }

    public Subscription lockForTracking(UUID accountId) {
        return find(accountId, true);
    }

    private Subscription find(UUID accountId, boolean lock) {
        // Shared row lock prevents a concurrent entitlement change during an ingestion transaction.
        String query = "select status, paid_until from subscriptions where account_id = ?"
                + (lock ? " for share" : "");
        return jdbc.query(query, (rs, n) -> map(rs), accountId).stream().findFirst()
                .orElseThrow(ApiException::notFound);
    }

    private Subscription map(ResultSet rs) throws SQLException {
        var paidUntil = rs.getTimestamp("paid_until");
        return new Subscription(SubscriptionStatus.valueOf(rs.getString("status")),
                paidUntil == null ? null : paidUntil.toInstant());
    }
}
