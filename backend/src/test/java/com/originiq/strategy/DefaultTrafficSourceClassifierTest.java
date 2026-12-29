package com.originiq.strategy;

import com.originiq.model.dto.request.TrackingBatch.Acquisition;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class DefaultTrafficSourceClassifierTest {
    private final DefaultTrafficSourceClassifier classifier = new DefaultTrafficSourceClassifier();

    @Test
    void campaignOverridesReferrerButDoesNotInventPaidTraffic() {
        var source = classifier.classify(new Acquisition(Instant.EPOCH, "/", "https://google.com", "TikTok", "cpc", "Launch"),
                "https://example.com");
        assertThat(source.source()).isEqualTo("tiktok");
        assertThat(source.medium()).isEqualTo("cpc");
        assertThat(source.campaign()).isEqualTo("launch");
    }

    @Test
    void googleReferrerAloneCannotProveAnAdClick() {
        var source = classifier.classify(new Acquisition(Instant.EPOCH, "/", "https://www.google.com", null, null, null),
                "https://example.com");
        assertThat(source.source()).isEqualTo("google");
        assertThat(source.medium()).isEqualTo("organic_or_unknown");
    }

    @Test
    void suffixMatchingAvoidsFalseAttribution() {
        var source = classifier.classify(new Acquisition(Instant.EPOCH, "/", "https://google.com.evil.example", null, null, null),
                "https://example.com");
        assertThat(source.source()).isEqualTo("google.com.evil.example");
    }

    @Test
    void missingAndInternalReferrersAreUnknown() {
        assertThat(classifier.classify(new Acquisition(Instant.EPOCH, "/", null, null, null, null),
                "https://example.com").source()).isEqualTo("direct/unknown");
        assertThat(classifier.classify(new Acquisition(Instant.EPOCH, "/", "https://example.com", null, null, null),
                "https://example.com").source()).isEqualTo("direct/unknown");
    }
}
