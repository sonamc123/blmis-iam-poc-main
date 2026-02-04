package com.blmis.apigateway.filter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Base64;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    @Value("${keycloak.server-url:http://keycloak:8080/auth}")
    private String keycloakServerUrl;

    @Value("${keycloak.realm:blmis}")
    private String keycloakRealm;

    @Value("${keycloak.public-key:}")
    private String keycloakPublicKey;

    private static final List<String> PUBLIC_ENDPOINTS = List.of(
            "/api/v1/auth/login",
            "/api/v1/auth/oauth2",
            "/api/v1/auth/password/forgot",
            "/api/v1/auth/refresh",
            "/actuator",
            "/swagger-ui",
            "/v3/api-docs"
    );

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        // Skip authentication for public endpoints
        if (isPublicEndpoint(path)) {
            return chain.filter(exchange);
        }

        String authHeader = request.getHeaders().getFirst("Authorization");
        
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            log.warn("Missing or invalid Authorization header for path: {}", path);
            return setUnauthorizedResponse(exchange);
        }

        String token = authHeader.substring(7);

        try {
            // Basic token validation - decode and check expiration
            // Full validation will be done by Spring Security OAuth2 Resource Server
            TokenInfo tokenInfo = parseToken(token);
            
            if (tokenInfo.isExpired()) {
                log.warn("Token has expired");
                return setUnauthorizedResponse(exchange);
            }
            
            // Add user info to headers for downstream services
            ServerHttpRequest modifiedRequest = request.mutate()
                    .header("X-User-Id", tokenInfo.getSubject())
                    .header("X-User-Name", tokenInfo.getPreferredUsername())
                    .header("X-User-Email", tokenInfo.getEmail())
                    .header("X-User-Roles", tokenInfo.getRoles())
                    .build();

            log.debug("Token parsed successfully for user: {}", tokenInfo.getPreferredUsername());
            return chain.filter(exchange.mutate().request(modifiedRequest).build());

        } catch (Exception e) {
            log.error("Error parsing token: {}", e.getMessage());
            return setUnauthorizedResponse(exchange);
        }
    }

    private boolean isPublicEndpoint(String path) {
        return PUBLIC_ENDPOINTS.stream().anyMatch(path::startsWith);
    }

    private TokenInfo parseToken(String token) throws Exception {
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new Exception("Invalid token format");
        }

        // Decode payload
        String payload = new String(Base64.getUrlDecoder().decode(parts[1]));
        
        // Extract token info using regex
        String subject = extractJsonField(payload, "sub");
        String preferredUsername = extractJsonField(payload, "preferred_username");
        String email = extractJsonField(payload, "email");
        long exp = Long.parseLong(extractJsonField(payload, "exp"));
        
        // Extract roles from realm_access
        String roles = extractRoles(payload);
        
        boolean isExpired = System.currentTimeMillis() / 1000 >= exp;
        
        return new TokenInfo(subject, preferredUsername, email, roles, isExpired);
    }
    
    private String extractJsonField(String json, String fieldName) {
        Pattern pattern = Pattern.compile("\"" + fieldName + "\"\\s*:\\s*\"([^\"]+)\"");
        Matcher matcher = pattern.matcher(json);
        if (matcher.find()) {
            return matcher.group(1);
        }
        // Try number field
        pattern = Pattern.compile("\"" + fieldName + "\"\\s*:\\s*(\\d+)");
        matcher = pattern.matcher(json);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return "";
    }
    
    private String extractRoles(String json) {
        Pattern pattern = Pattern.compile("\"realm_access\"\\s*:\\s*\\{\\s*\"roles\"\\s*:\\s*\\[([^\\]]+)\\]");
        Matcher matcher = pattern.matcher(json);
        if (matcher.find()) {
            String rolesStr = matcher.group(1);
            return rolesStr.replaceAll("\"", "").replaceAll("\\s", "");
        }
        return "";
    }
    
    private static class TokenInfo {
        private final String subject;
        private final String preferredUsername;
        private final String email;
        private final String roles;
        private final boolean expired;
        
        public TokenInfo(String subject, String preferredUsername, String email, String roles, boolean expired) {
            this.subject = subject;
            this.preferredUsername = preferredUsername;
            this.email = email;
            this.roles = roles;
            this.expired = expired;
        }
        
        public String getSubject() { return subject; }
        public String getPreferredUsername() { return preferredUsername; }
        public String getEmail() { return email; }
        public String getRoles() { return roles; }
        public boolean isExpired() { return expired; }
    }

    private Mono<Void> setUnauthorizedResponse(ServerWebExchange exchange) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().add("Content-Type", "application/json");
        return response.setComplete();
    }

    @Override
    public int getOrder() {
        return -100; // High priority - run before other filters
    }
}

