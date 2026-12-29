package com.originiq.service;

import com.originiq.model.dto.request.WebsiteRequest;
import com.originiq.model.dto.response.*;
import com.originiq.model.entity.Website;
import java.util.List;
import java.util.UUID;

public interface WebsiteService {
    WebsiteResponse register(UUID accountId, WebsiteRequest request);
    List<WebsiteResponse> list(UUID accountId);
    Website requireOwned(UUID accountId, UUID siteId);
    Website requireTrackingOrigin(UUID siteId, String origin);
    SdkConfigResponse config(UUID siteId, String origin);
}
