package com.originiq.repository;

import com.originiq.model.entity.Account;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AccountRepository {
    private final JdbcTemplate jdbc;

    public AccountRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public Optional<Account> findByEmail(String email) {
        return jdbc.query("select id, email, password_hash from accounts where email = ?",
                (rs, n) -> new Account(rs.getObject("id", UUID.class), rs.getString("email"),
                        rs.getString("password_hash")), email).stream().findFirst();
    }

    public boolean insert(Account account) {
        return jdbc.update("""
                insert into accounts(id, email, password_hash) values (?, ?, ?)
                on conflict(email) do nothing
                """, account.id(), account.email(), account.passwordHash()) == 1;
    }
}
