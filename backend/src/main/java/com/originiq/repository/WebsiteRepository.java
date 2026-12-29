package com.originiq.repository;

import com.originiq.model.entity.Website;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class WebsiteRepository {
    private final JdbcTemplate jdbc;
    private static final String COLUMNS = "select id, account_id, origin, created_at from websites";

    public WebsiteRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public Optional<Website> findPublic(UUID siteId) {
        return jdbc.query(COLUMNS + " where id = ?", (rs, n) -> map(rs), siteId).stream().findFirst();
    }

    public Optional<Website> findOwned(UUID accountId, UUID siteId) {
        return jdbc.query(COLUMNS + " where id = ? and account_id = ?", (rs, n) -> map(rs), siteId, accountId)
                .stream().findFirst();
    }

    public List<Website> findAllOwned(UUID accountId) {
        return jdbc.query(COLUMNS + " where account_id = ? order by created_at, id", (rs, n) -> map(rs), accountId);
    }

    public boolean insert(Website site) {
        return jdbc.update("""
                insert into websites(id, account_id, origin, created_at) values (?, ?, ?, ?)
                on conflict(account_id, origin) do nothing
                """, site.id(), site.accountId(), site.origin(), Timestamp.from(site.createdAt())) == 1;
    }

    private Website map(ResultSet rs) throws SQLException {
        return new Website(rs.getObject("id", UUID.class), rs.getObject("account_id", UUID.class),
                rs.getString("origin"), rs.getTimestamp("created_at").toInstant());
    }
}
