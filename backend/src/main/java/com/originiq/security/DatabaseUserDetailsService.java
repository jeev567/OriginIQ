package com.originiq.security;

import com.originiq.repository.AccountRepository;
import java.util.Locale;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

@Service
public class DatabaseUserDetailsService implements UserDetailsService {
    private final AccountRepository accounts;

    public DatabaseUserDetailsService(AccountRepository accounts) { this.accounts = accounts; }

    @Override
    public UserDetails loadUserByUsername(String username) {
        return accounts.findByEmail(username.strip().toLowerCase(Locale.ROOT))
                .map(account -> User.withUsername(account.email()).password(account.passwordHash()).roles("CUSTOMER").build())
                .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));
    }
}
