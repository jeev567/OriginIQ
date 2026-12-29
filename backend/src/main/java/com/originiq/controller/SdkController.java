package com.originiq.controller;

import com.originiq.model.dto.response.*;
import com.originiq.service.*;
import com.originiq.util.TrackingPayloadReader;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/sdk")
public class SdkController {
    private final WebsiteService websites;
    private final TrackingService tracking;
    private final TrackingPayloadReader reader;

    public SdkController(WebsiteService websites, TrackingService tracking, TrackingPayloadReader reader) {
        this.websites = websites;
        this.tracking = tracking;
        this.reader = reader;
    }

    @GetMapping("/config/{siteId}")
    public ResponseEntity<SdkConfigResponse> config(@PathVariable UUID siteId,
                                                   @RequestHeader(value = "Origin", required = false) String origin) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(websites.config(siteId, origin));
    }

    @PostMapping(value = "/events/batch", consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.TEXT_PLAIN_VALUE})
    public ResponseEntity<TrackingResponse> ingest(HttpServletRequest request,
                                                   @RequestHeader(value = "Origin", required = false) String origin)
            throws IOException {
        // text/plain supports sendBeacon without a cross-origin JSON preflight; both parse the same JSON.
        var batch = reader.read(request.getInputStream());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(tracking.ingest(batch, origin));
    }
}
