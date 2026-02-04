package com.blmis.apigateway.filter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpRequestDecorator;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Component
public class RequestLoggingFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String requestId = request.getId();
        String method = request.getMethod().toString();
        String path = request.getURI().getPath();
        String queryParams = request.getURI().getQuery() != null ? "?" + request.getURI().getQuery() : "";
        String clientIp = getClientIp(request);
        String userAgent = request.getHeaders().getFirst("User-Agent");
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);

        // Log request
        log.info("[REQUEST] [{}] {} {} {}{} | IP: {} | User-Agent: {} | Timestamp: {}",
                requestId, method, path, queryParams, clientIp, userAgent, timestamp);

        // Log request headers (excluding sensitive ones)
        request.getHeaders().forEach((name, values) -> {
            if (!isSensitiveHeader(name)) {
                log.debug("[REQUEST-HEADER] [{}] {}: {}", requestId, name, values);
            }
        });

        // Capture request body
        ServerHttpRequestDecorator requestDecorator = new ServerHttpRequestDecorator(request) {
            @Override
            public Flux<DataBuffer> getBody() {
                return super.getBody().doOnNext(dataBuffer -> {
                    byte[] bytes = new byte[dataBuffer.readableByteCount()];
                    dataBuffer.read(bytes);
                    DataBufferUtils.release(dataBuffer);
                    String body = new String(bytes, StandardCharsets.UTF_8);
                    if (!body.isEmpty() && body.length() < 1000) { // Log only if body is not too large
                        log.debug("[REQUEST-BODY] [{}] {}", requestId, body);
                    }
                });
            }
        };

        // Capture response
        ServerHttpResponse response = exchange.getResponse();
        ServerHttpResponseDecorator responseDecorator = new ServerHttpResponseDecorator(response) {
            @Override
            public Mono<Void> writeWith(org.reactivestreams.Publisher<? extends DataBuffer> body) {
                return super.writeWith(
                        Flux.from(body)
                                .doOnNext(dataBuffer -> {
                                    byte[] bytes = new byte[dataBuffer.readableByteCount()];
                                    dataBuffer.read(bytes);
                                    DataBufferUtils.release(dataBuffer);
                                    String responseBody = new String(bytes, StandardCharsets.UTF_8);
                                    int statusCode = response.getStatusCode() != null ? response.getStatusCode().value() : 0;
                                    long responseTime = System.currentTimeMillis();
                                    
                                    log.info("[RESPONSE] [{}] Status: {} | Size: {} bytes | Timestamp: {}",
                                            requestId, statusCode, bytes.length, timestamp);
                                    
                                    if (!responseBody.isEmpty() && responseBody.length() < 1000) {
                                        log.debug("[RESPONSE-BODY] [{}] {}", requestId, responseBody);
                                    }
                                })
                );
            }
        };

        return chain.filter(exchange.mutate()
                .request(requestDecorator)
                .response(responseDecorator)
                .build());
    }

    private String getClientIp(ServerHttpRequest request) {
        String xForwardedFor = request.getHeaders().getFirst("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        String xRealIp = request.getHeaders().getFirst("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }
        return request.getRemoteAddress() != null ? request.getRemoteAddress().getAddress().getHostAddress() : "unknown";
    }

    private boolean isSensitiveHeader(String headerName) {
        String lowerHeader = headerName.toLowerCase();
        return lowerHeader.contains("authorization") ||
               lowerHeader.contains("cookie") ||
               lowerHeader.contains("x-api-key") ||
               lowerHeader.contains("password") ||
               lowerHeader.contains("secret");
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 1; // Run after JWT filter
    }
}

