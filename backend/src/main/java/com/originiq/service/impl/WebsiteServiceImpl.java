package com.originiq.service.impl;

import com.originiq.config.OriginIqProperties;
import com.originiq.exception.ApiException;
import com.originiq.model.dto.request.WebsiteRequest;
import com.originiq.model.dto.response.*;
import com.originiq.model.entity.Website;
import com.originiq.repository.WebsiteRepository;
import com.originiq.service.*;
import com.originiq.util.UrlSanitizer;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.slf4j.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WebsiteServiceImpl implements WebsiteService {
    private static final Logger log = LoggerFactory.getLogger(WebsiteServiceImpl.class);
    private final WebsiteRepository websites;
    private final SubscriptionService subscriptions;
    private final OriginIqProperties properties;
    private final Clock clock;

    public WebsiteServiceImpl(WebsiteRepository websites, SubscriptionService subscriptions,
                              OriginIqProperties properties, Clock clock) {
        this.websites = websites;
        this.subscriptions = subscriptions;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    @Transactional
    public WebsiteResponse register(UUID accountId, WebsiteRequest request) {
        subscriptions.requireActive(accountId);
        var site = new Website(UUID.randomUUID(), accountId, UrlSanitizer.origin(request.origin()), clock.instant());
        if (!websites.insert(site)) {
            throw new ApiException(HttpStatus.CONFLICT, "WEBSITE_EXISTS", "Website already registered.");
        }
        log.atInfo().addKeyValue("siteId", site.id()).addKeyValue("accountId", accountId).log("Website registered");
        return response(site, true);
    }

    @Override
    public List<WebsiteResponse> list(UUID accountId) {
        boolean enabled = subscriptions.trackingEnabled(accountId);
        return websites.findAllOwned(accountId).stream().map(site -> response(site, enabled)).toList();
    }

    @Override
    public Website requireOwned(UUID accountId, UUID siteId) {
        return websites.findOwned(accountId, siteId).orElseThrow(ApiException::notFound);
    }

    @Override
    public Website requireTrackingOrigin(UUID siteId, String origin) {
        var site = websites.findPublic(siteId).orElseThrow(ApiException::notFound);
        if (origin == null || !site.origin().equals(origin)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ORIGIN_NOT_ALLOWED", "Origin is not registered.");
        }
        return site;
    }

    @Override
    public SdkConfigResponse config(UUID siteId, String origin) {
        var site = requireTrackingOrigin(siteId, origin);
        var tracking = properties.tracking();
        return new SdkConfigResponse(site.id(), subscriptions.trackingEnabled(site.accountId()),
                tracking.heartbeatSeconds(), tracking.flushSeconds(), tracking.maxEvents(), tracking.inactivityMinutes());
    }

    private WebsiteResponse response(Website site, boolean enabled) {
        String base = properties.sdkBaseUrl().replaceAll("/+$", "");
        String script = enabled ? "<script defer src=\"" + base + "/sdk/v1/tracker.js\" data-site-id=\""
                + site.id() + "\"></script>" : null;
        return new WebsiteResponse(site.id(), site.origin(), site.createdAt(), enabled, script);
    }
}
