package com.bookstore.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

@Configuration
public class SecurityConfig {

    /**
     * The session JWT travels in an HttpOnly, SameSite=Strict cookie. Because the cookie is never readable by
     * scripts and is not sent on cross-site requests, CSRF tokens are not used (stateless API, no form posts).
     */
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        PathPatternRequestMatcher.Builder m = PathPatternRequestMatcher.withDefaults();
        RequestMatcher publicEndpoints = new OrRequestMatcher(
                m.matcher(HttpMethod.POST, "/api/auth/register"),
                m.matcher(HttpMethod.POST, "/api/auth/login"),
                m.matcher(HttpMethod.POST, "/api/auth/logout"),
                m.matcher(HttpMethod.GET, "/api/categories"),
                m.matcher(HttpMethod.GET, "/api/brands"),
                m.matcher(HttpMethod.GET, "/api/books"),
                m.matcher(HttpMethod.GET, "/api/books/**"),
                m.matcher("/actuator/health/**"),
                m.matcher("/actuator/health"),
                m.matcher("/v3/api-docs/**"),
                m.matcher("/swagger-ui/**"),
                m.matcher("/swagger-ui.html"));

        // Public endpoints ignore the cookie entirely, so a stale/expired session can never block them.
        BearerTokenResolver cookieResolver = request ->
                publicEndpoints.matches(request) ? null : SessionTokenService.readToken(request);

        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(publicEndpoints).permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o
                        .bearerTokenResolver(cookieResolver)
                        .jwt(Customizer.withDefaults()));
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }
}
