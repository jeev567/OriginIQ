package com.originiq.service.impl;

import com.originiq.exception.ApiException;
import com.originiq.model.dto.request.RegisterRequest;
import com.originiq.model.entity.Account;
import com.originiq.repository.AccountRepository;
import com.originiq.repository.SubscriptionRepository;
import com.originiq.service.AccountService;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountServiceImpl implements AccountService {
    private static final Logger log = LoggerFactory.getLogger(AccountServiceImpl.class);
    private final AccountRepository accounts;
    private final SubscriptionRepository subscriptions;
    private final PasswordEncoder encoder;

    public AccountServiceImpl(AccountRepository accounts, SubscriptionRepository subscriptions, PasswordEncoder encoder) {
        this.accounts = accounts;
        this.subscriptions = subscriptions;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public UUID register(RegisterRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw ApiException.badRequest("Password exceeds the maximum UTF-8 byte length.");
        }
        var account = new Account(UUID.randomUUID(), request.email().strip().toLowerCase(Locale.ROOT),
                encoder.encode(request.password()));
        if (!accounts.insert(account)) {
            throw new ApiException(HttpStatus.CONFLICT, "ACCOUNT_EXISTS", "Unable to register this email.");
        }
        subscriptions.createDemo(account.id());
        log.atInfo().addKeyValue("accountId", account.id()).log("Account registered in demo mode");
        return account.id();
    }

    @Override
    public UUID accountId(String authenticatedEmail) {
        return accounts.findByEmail(authenticatedEmail).map(Account::id).orElseThrow(ApiException::notFound);
    }
}
