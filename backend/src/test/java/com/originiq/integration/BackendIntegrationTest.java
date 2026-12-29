package com.originiq.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.originiq.model.dto.request.TrackingBatch;
import com.originiq.model.enums.EventType;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"server.servlet.session.cookie.secure=false"})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class BackendIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> database = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", database::getJdbcUrl);
        registry.add("spring.datasource.username", database::getUsername);
        registry.add("spring.datasource.password", database::getPassword);
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired JdbcTemplate jdbc;

    @Test
    void documentationIsNotPublicOutsideLocalProfile() throws Exception {
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isUnauthorized());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isUnauthorized());
    }

    @Test
    void registrationLoginAndDemo() throws Exception {
        String email = register();
        mvc.perform(get("/api/v1/analytics/demo")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/login").with(csrf())
                        .param("email", email).param("password", "Strong-Test-Password-123"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/billing").with(user(email)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DEMO"));
        mvc.perform(get("/api/v1/analytics/demo").with(user(email)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.demo").value(true));
        mvc.perform(post("/api/v1/websites").with(user(email)).with(csrf())
                        .contentType("application/json").content("{\"origin\":\"https://example.com\"}"))
                .andExpect(status().isPaymentRequired());
        mvc.perform(post("/api/v1/websites").with(user(email))
                        .contentType("application/json").content("{\"origin\":\"https://example.com\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void paidTrackingIsIdempotentAndTenantIsolatedAndStopsAfterExpiry() throws Exception {
        String owner = register();
        String other = register();
        jdbc.update("""
                update subscriptions set status = 'ACTIVE', paid_until = now() + interval '1 day'
                where account_id = (select id from accounts where email = ?)
                """, owner);
        var response = mvc.perform(post("/api/v1/websites").with(user(owner)).with(csrf())
                        .contentType("application/json").content("{\"origin\":\"https://shop.example\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        UUID site = UUID.fromString(mapper.readTree(response).get("siteId").asText());
        mvc.perform(get("/api/v1/sdk/config/" + site).header("Origin", "https://shop.example"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.trackingEnabled").value(true));
        mvc.perform(get("/api/v1/sdk/config/" + site).header("Origin", "https://unrelated.example"))
                .andExpect(status().isForbidden());

        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        Instant start = now.minusSeconds(90);
        UUID session = UUID.randomUUID(), visitor = UUID.randomUUID(), pageView = UUID.randomUUID();
        var acquisition = new TrackingBatch.Acquisition(start, "/", "https://google.com", "google", "cpc", "launch");
        var batch = new TrackingBatch("1.0", site, visitor, session, UUID.randomUUID(), new TrackingBatch.Consent(true), acquisition,
                List.of(new TrackingBatch.Event(UUID.randomUUID(), pageView, EventType.PAGE_EXIT, "/", now, 80000L),
                        new TrackingBatch.Event(UUID.randomUUID(), pageView, EventType.PAGE_ENTER, "/", start, 0L)));
        String payload = mapper.writeValueAsString(batch);
        mvc.perform(post("/api/v1/sdk/events/batch").header("Origin", "https://shop.example")
                        .contentType("application/json").content(payload))
                .andExpect(status().isOk()).andExpect(jsonPath("$.accepted").value(2));
        mvc.perform(post("/api/v1/sdk/events/batch").header("Origin", "https://shop.example")
                        .contentType("text/plain").content(payload))
                .andExpect(status().isOk()).andExpect(jsonPath("$.duplicates").value(2));

        mvc.perform(get("/api/v1/websites/" + site + "/analytics").with(user(owner)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.overview.sessions").value(1))
                .andExpect(jsonPath("$.overview.pageViews").value(1))
                .andExpect(jsonPath("$.sources[0].source").value("google"))
                .andExpect(jsonPath("$.pages[0].averageActiveDurationMs").value(80000));
        mvc.perform(get("/api/v1/websites/" + site + "/sessions/" + session).with(user(owner)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.pages[0].activeDurationMs").value(80000))
                .andExpect(jsonPath("$.pages[0].exitObserved").value(true));
        mvc.perform(get("/api/v1/websites/" + site + "/analytics").with(user(other)))
                .andExpect(status().isNotFound());

        jdbc.update("update subscriptions set paid_until = now() - interval '1 second' where account_id = (select id from accounts where email = ?)", owner);
        mvc.perform(get("/api/v1/billing").with(user(owner)))
                .andExpect(jsonPath("$.status").value("EXPIRED"));
        mvc.perform(get("/api/v1/sdk/config/" + site).header("Origin", "https://shop.example"))
                .andExpect(jsonPath("$.trackingEnabled").value(false));
        mvc.perform(post("/api/v1/sdk/events/batch").header("Origin", "https://shop.example")
                        .contentType("application/json").content(payload))
                .andExpect(status().isPaymentRequired());
    }

    private String register() throws Exception {
        String email = UUID.randomUUID() + "@example.com";
        mvc.perform(post("/api/v1/auth/register").with(csrf()).contentType("application/json")
                        .content(mapper.writeValueAsString(Map.of("email", email, "password", "Strong-Test-Password-123"))))
                .andExpect(status().isCreated());
        return email;
    }
}
