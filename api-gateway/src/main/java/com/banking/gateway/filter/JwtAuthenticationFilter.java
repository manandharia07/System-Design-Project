package com.banking.gateway.filter;

import com.banking.gateway.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    private final JwtUtil jwtUtil;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        
        // Skip JWT validation for auth endpoints (signup/login)
        if (request.getPath().value().startsWith("/api/auth/")) {
            log.debug("Skipping JWT validation for auth endpoint: {}", request.getPath());
            return chain.filter(exchange);
        }
        
        // Try to extract and validate JWT token
        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            try {
                String token = authHeader.substring(7);
                if (jwtUtil.isTokenValid(token)) {
                    Long accountId = jwtUtil.extractAccountId(token);
                    String email = jwtUtil.extractEmail(token);
                    
                    log.debug("Valid JWT token for user: {} (Account ID: {})", email, accountId);
                    
                    // Add user info to request headers for downstream services
                    ServerHttpRequest modifiedRequest = request.mutate()
                            .header("X-User-Email", email)
                            .header("X-User-Account-Id", String.valueOf(accountId))
                            .build();
                    
                    return chain.filter(exchange.mutate().request(modifiedRequest).build());
                }
            } catch (Exception e) {
                log.warn("Invalid JWT token: {}", e.getMessage());
            }
        }
        
        // For demo purposes, allow requests without JWT (optional authentication)
        // In production, you might want to reject unauthenticated requests here
        log.debug("No valid JWT token found, proceeding without authentication");
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return -100; // Execute before other filters
    }
}
