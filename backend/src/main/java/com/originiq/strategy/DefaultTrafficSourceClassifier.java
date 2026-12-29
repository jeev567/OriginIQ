package com.originiq.strategy;

import com.originiq.model.dto.request.TrackingBatch.Acquisition;
import com.originiq.util.UrlSanitizer;
import java.net.URI;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class DefaultTrafficSourceClassifier implements TrafficSourceClassifier {
    @Override
    public Source classify(Acquisition acquisition, String websiteOrigin) {
        String referrer = acquisition.referrer() == null || acquisition.referrer().isBlank()
                ? null : UrlSanitizer.origin(acquisition.referrer());
        String campaign = UrlSanitizer.campaignLabel(acquisition.utmCampaign());
        String source = UrlSanitizer.campaignLabel(acquisition.utmSource());
        String medium = UrlSanitizer.campaignLabel(acquisition.utmMedium());
        if (source != null) {
            return new Source(normalizeAlias(source), medium == null ? "unknown" : medium, campaign, referrer);
        }
        if (referrer == null || referrer.equals(websiteOrigin)) {
            return new Source("direct/unknown", medium == null ? "unknown" : medium, campaign, referrer);
        }
        String host = URI.create(referrer).getHost().toLowerCase(Locale.ROOT);
        String platform = knownPlatform(host);
        String inferredMedium = switch (platform) {
            case "google", "bing", "yahoo", "duckduckgo" -> "organic_or_unknown";
            case "tiktok", "instagram", "facebook", "linkedin", "youtube", "x", "reddit" -> "social_or_unknown";
            default -> "referral";
        };
        return new Source(platform, medium == null ? inferredMedium : medium, campaign, referrer);
    }

    private String normalizeAlias(String source) {
        return switch (source) {
            case "google_ads", "google ads", "google.com" -> "google";
            case "fb", "facebook.com" -> "facebook";
            case "ig", "instagram.com" -> "instagram";
            case "tiktok.com" -> "tiktok";
            default -> source;
        };
    }

    private String knownPlatform(String host) {
        if (domain(host, "google.com") || domain(host, "google.co.uk") || domain(host, "google.ca")
                || domain(host, "google.co.in") || domain(host, "google.de") || domain(host, "google.fr")) return "google";
        if (domain(host, "tiktok.com")) return "tiktok";
        if (domain(host, "instagram.com")) return "instagram";
        if (domain(host, "facebook.com") || domain(host, "fb.com")) return "facebook";
        if (domain(host, "linkedin.com")) return "linkedin";
        if (domain(host, "youtube.com") || domain(host, "youtu.be")) return "youtube";
        if (domain(host, "bing.com")) return "bing";
        if (domain(host, "yahoo.com")) return "yahoo";
        if (domain(host, "duckduckgo.com")) return "duckduckgo";
        if (domain(host, "x.com") || domain(host, "twitter.com") || domain(host, "t.co")) return "x";
        if (domain(host, "reddit.com")) return "reddit";
        return host.length() <= 100 ? host : "other";
    }

    private boolean domain(String host, String domain) {
        return host.equals(domain) || host.endsWith("." + domain);
    }
}
