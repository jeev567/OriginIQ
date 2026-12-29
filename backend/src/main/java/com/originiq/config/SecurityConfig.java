package com.originiq.config;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.web.cors.*;

@Configuration
public class SecurityConfig {
    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(OriginIqProperties properties) {
        var sdk = new CorsConfiguration();
        sdk.setAllowedOrigins(List.of("*"));
        sdk.setAllowedMethods(List.of("GET", "POST", "OPTIONS"));
        sdk.setAllowedHeaders(List.of("Content-Type"));
        sdk.setExposedHeaders(List.of("X-Correlation-Id"));
        sdk.setAllowCredentials(false);
        sdk.setMaxAge(300L);

        var dashboard = new CorsConfiguration();
        dashboard.setAllowedOrigins(List.of(properties.dashboardOrigin()));
        dashboard.setAllowedMethods(List.of("GET", "POST", "OPTIONS"));
        dashboard.setAllowedHeaders(List.of("Content-Type", "X-CSRF-TOKEN"));
        dashboard.setExposedHeaders(List.of("X-Correlation-Id"));
        dashboard.setAllowCredentials(true);
        dashboard.setMaxAge(300L);

        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/v1/sdk/**", sdk);
        source.registerCorsConfiguration("/api/v1/**", dashboard);
        return source;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, @Qualifier("corsConfigurationSource") CorsConfigurationSource cors,
                                            Environment environment) throws Exception {
        http.cors(config -> config.configurationSource(cors))
                .csrf(csrf -> csrf.csrfTokenRepository(new HttpSessionCsrfTokenRepository())
                        .ignoringRequestMatchers("/api/v1/sdk/**"))
                .authorizeHttpRequests(auth -> {
                    if (environment.acceptsProfiles(Profiles.of("local"))) {
                        auth.requestMatchers(HttpMethod.GET, "/swagger-ui.html", "/swagger-ui/**",
                                "/v3/api-docs", "/v3/api-docs/**", "/v3/api-docs.yaml").permitAll();
                    }
                    auth.requestMatchers("/actuator/health", "/api/v1/auth/csrf", "/api/v1/auth/register",
                            "/api/v1/auth/login", "/api/v1/sdk/**").permitAll()
                            .anyRequest().authenticated();
                })
                .formLogin(form -> form.loginProcessingUrl("/api/v1/auth/login").usernameParameter("email")
                        .successHandler((request, response, authentication) -> {
                            log.info("Customer authentication succeeded");
                            response.setStatus(204);
                        })
                        .failureHandler((request, response, exception) -> {
                            log.warn("Customer authentication failed");
                            writeProblem(response, 401, "INVALID_CREDENTIALS");
                        }))
                .logout(logout -> logout.logoutUrl("/api/v1/auth/logout")
                        .logoutSuccessHandler((request, response, authentication) -> response.setStatus(204)))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, ex) -> writeProblem(response, 401, "UNAUTHENTICATED"))
                        .accessDeniedHandler((request, response, ex) -> writeProblem(response, 403, "ACCESS_DENIED")))
                .requestCache(cache -> cache.disable());
        return http.build();
    }

    private void writeProblem(HttpServletResponse response, int status, String code) throws IOException {
        response.setStatus(status);
        response.setContentType("application/problem+json");
        response.getWriter().write("{\"status\":" + status + ",\"code\":\"" + code + "\"}");
    }
}
