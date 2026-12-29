package com.originiq.util;

import com.originiq.exception.ApiException;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class UrlSanitizerTest {
    @Test
    void originCanonicalizesDefaultPortsAndCase() {
        assertThat(UrlSanitizer.origin("HTTPS://EXAMPLE.COM:443/")).isEqualTo("https://example.com");
        assertThat(UrlSanitizer.origin("http://localhost:3000")).isEqualTo("http://localhost:3000");
    }

    @Test
    void rejectsFullUrlsAndSecretsInQueries() {
        assertThatThrownBy(() -> UrlSanitizer.origin("https://user:pass@example.com")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> UrlSanitizer.origin("https://example.com?token=abc")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> UrlSanitizer.page("/reset?token=abc")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> UrlSanitizer.page("//example.com")).isInstanceOf(ApiException.class);
    }
}
