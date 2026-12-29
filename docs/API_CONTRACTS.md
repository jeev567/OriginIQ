# Tracking contract v1

POST /api/v1/sdk/events/batch (JSON or text/plain JSON for beacon); Origin must exactly match the registered HTTP(S) origin.

```json
{
  "schemaVersion": "1.0",
  "siteId": "10000000-0000-4000-8000-000000000001",
  "visitorId": "10000000-0000-4000-8000-000000000002",
  "sessionId": "10000000-0000-4000-8000-000000000003",
  "batchId": "10000000-0000-4000-8000-000000000004",
  "consent": { "analytics": true },
  "acquisition": {
    "startedAt": "2026-12-28T17:00:00.000Z",
    "landingPage": "/",
    "referrer": "https://www.google.com",
    "utmSource": "google",
    "utmMedium": "cpc",
    "utmCampaign": "winter-sale"
  },
  "events": [
    {
      "eventId": "10000000-0000-4000-8000-000000000005",
      "pageViewId": "10000000-0000-4000-8000-000000000006",
      "type": "PAGE_ENTER",
      "page": "/",
      "timestamp": "2026-12-28T17:00:00.000Z"
    },
    {
      "eventId": "10000000-0000-4000-8000-000000000007",
      "pageViewId": "10000000-0000-4000-8000-000000000006",
      "type": "PAGE_EXIT",
      "page": "/",
      "timestamp": "2026-12-28T17:01:20.000Z",
      "activeDurationMs": 75000
    }
  ]
}
```

The example is illustrative. Use current UTC timestamps and your registered site UUID for a test. The visitor/session/pageView/event IDs are client-generated random UUIDs. Scope visitors to a single origin; session IDs reset after 30 minutes of inactivity. Do not create IDs or send analytics without consent. Each session's acquisition object is fixed at session creation. The browser must provide the normalized origin only for the referrer, a safe path (prefer route templates for dynamic paths), and explicitly tagged UTM labels. Never send raw query strings, hashes, form values, email addresses, tokens, or identifying URL path segments. Do not fingerprint or collect raw IP addresses.

| Event | Semantics |
| --- | --- |
| SESSION_START | Optional, timestamp equals acquisition.startedAt, page equals landingPage, no pageViewId or activeDurationMs |
| PAGE_ENTER | New pageViewId each page navigation; active duration absent/0 |
| HEARTBEAT | Same pageViewId, cumulative visible/active milliseconds |
| PAGE_EXIT | Same pageViewId, final cumulative active milliseconds, best-effort |

All timestamps use ISO 8601 UTC (millisecond precision for session start). Events must be no earlier than session start, at most 24 hours after start and no more than 5 minutes into the future. Session start must be within 7 days. UTM labels support basic ASCII letters, digits, spaces, dots, underscores and hyphens; the SDK should omit unsupported values rather than leaking arbitrary URL values. Device data is deliberately excluded as unnecessary for this MVP.

Each batch is at most 20 events and 32 KiB by default. Batch response 200: `{"accepted":2,"duplicates":0}`. Whole batch is atomic; retry transient failures with the **same event IDs**, bounded backoff and jitter. 400 invalid, 403 wrong origin, 404 unknown site, 402 inactive subscription, 413 oversized. Back off on 429/5xx; stop collection for disabled entitlement. Browser events are best-effort, not billing-grade.

GET /api/v1/sdk/config/{siteId} supplies trackingEnabled, heartbeatIntervalSeconds, flushIntervalSeconds, maxBatchSize and inactivityTimeoutMinutes. No customer credentials are included in SDK requests. CORS isn't authentication: site IDs and Origin are public/spoofable by non-browser clients; protect ingestion using edge rate controls and abuse detection before public launch.

## Analytics contract

Authenticated customer endpoints never accept a customer ID from the browser. Site ownership is derived from the session. Date range `from=YYYY-MM-DD&to=YYYY-MM-DD` uses UTC, inclusive start and exclusive end (defaults to last 30 days including today, max 90). Sessions are selected by their start date; their complete observed journey is included. Summary results include overview, sources (source/medium/campaign, top 100), pages (top 100), and daily traffic. Unique visitors across source groupings may overlap; use overview for total unique visitors. Session list uses limit 1–100 and offset 0–10000; detail contains up to 500 page views with a truncation flag.

- Session duration = latest observed event minus session start (not a guaranteed actual close time).
- Page duration = latest observed page event minus first observed page event; observed enter/exit timestamps can be null, and exitObserved indicates a delivered exit. Active duration = maximum cumulative active milliseconds reported for that page view, not a sum of heartbeats.
- Entry and exit-page metrics use first and last observed pages, including still-open sessions. Missing exits are not treated as confirmed closures.
- Attribution prioritizes explicit UTM source/medium/campaign, then recognized referrer domains, then direct/unknown. Referrer and organic_or_unknown/social_or_unknown do not establish whether traffic was paid.
- Traffic and engagement are signals, not advertising ROI. Conversion counts, revenue and ad spend are future work. Do not recommend advertising spend solely based on traffic volume.
- Demo data is synthetic, separate from all live tables. Demo journeys are illustrative samples.
