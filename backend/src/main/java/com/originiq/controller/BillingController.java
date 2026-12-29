package com.originiq.controller;

import com.originiq.model.dto.response.BillingResponse;
import com.originiq.service.*;
import java.security.Principal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/billing")
public class BillingController {
    private final AccountService accounts;
    private final SubscriptionService subscriptions;

    public BillingController(AccountService accounts, SubscriptionService subscriptions) {
        this.accounts = accounts;
        this.subscriptions = subscriptions;
    }

    @GetMapping
    public BillingResponse billing(Principal principal) {
        return subscriptions.billing(accounts.accountId(principal.getName()));
    }
}
