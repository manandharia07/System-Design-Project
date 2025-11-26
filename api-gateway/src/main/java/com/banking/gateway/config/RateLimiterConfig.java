package com.banking.gateway.config;

import com.banking.gateway.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import reactor.core.publisher.Mono;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class RateLimiterConfig {

    private final JwtUtil jwtUtil;

    /**
     * KeyResolver for rate limiting based on JWT subject (user email) for authenticated requests,
     * or IP address for unauthenticated requests (like auth endpoints).
     */
    @Bean
    public KeyResolver userKeyResolver() {
        return exchange -> {
            // Try to get JWT token from Authorization header
            String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
            
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                try {
                    String token = authHeader.substring(7);
                    if (jwtUtil.isTokenValid(token)) {
                        String email = jwtUtil.extractEmail(token);
                        log.debug("Rate limiting by user: {}", email);
                        return Mono.just(email);
                    }
                } catch (Exception e) {
                    log.warn("Invalid JWT token for rate limiting: {}", e.getMessage());
                }
            }
            
            // Fallback to IP-based rate limiting for unauthenticated requests
            String ip = exchange.getRequest()
                    .getRemoteAddress()
                    .getAddress()
                    .getHostAddress();
            log.debug("Rate limiting by IP: {}", ip);
            return Mono.just(ip);
        };
    }
}
