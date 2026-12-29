package com.originiq.controller;

import com.originiq.model.dto.request.WebsiteRequest;
import com.originiq.model.dto.response.WebsiteResponse;
import com.originiq.service.*;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/websites")
public class WebsiteController {
    private final AccountService accounts;
    private final WebsiteService websites;

    public WebsiteController(AccountService accounts, WebsiteService websites) {
        this.accounts = accounts;
        this.websites = websites;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public WebsiteResponse register(Principal principal, @Valid @RequestBody WebsiteRequest request) {
        return websites.register(accounts.accountId(principal.getName()), request);
    }

    @GetMapping
    public List<WebsiteResponse> list(Principal principal) {
        return websites.list(accounts.accountId(principal.getName()));
    }
}
