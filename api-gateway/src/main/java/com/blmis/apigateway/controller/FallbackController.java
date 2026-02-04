package com.blmis.apigateway.controller;

import com.blmis.common.dto.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/fallback")
public class FallbackController {

    private static final Logger log = LoggerFactory.getLogger(FallbackController.class);

    @GetMapping("/auth")
    public ResponseEntity<ApiResponse<Map<String, Object>>> authFallback() {
        log.warn("Auth service circuit breaker opened - returning fallback response");
        Map<String, Object> fallback = new HashMap<>();
        fallback.put("message", "Auth service is temporarily unavailable. Please try again later.");
        fallback.put("timestamp", LocalDateTime.now().toString());
        fallback.put("status", "SERVICE_UNAVAILABLE");
        
        ApiResponse<Map<String, Object>> response = new ApiResponse<>();
        response.setSuccess(false);
        response.setMessage("Auth service unavailable");
        response.setErrorCode("SERVICE_UNAVAILABLE");
        response.setData(fallback);
        response.setTimestamp(LocalDateTime.now());
        
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(response);
    }

    @GetMapping("/iam")
    public ResponseEntity<ApiResponse<Map<String, Object>>> iamFallback() {
        log.warn("IAM service circuit breaker opened - returning fallback response");
        Map<String, Object> fallback = new HashMap<>();
        fallback.put("message", "IAM service is temporarily unavailable. Please try again later.");
        fallback.put("timestamp", LocalDateTime.now().toString());
        fallback.put("status", "SERVICE_UNAVAILABLE");
        
        ApiResponse<Map<String, Object>> response = new ApiResponse<>();
        response.setSuccess(false);
        response.setMessage("IAM service unavailable");
        response.setErrorCode("SERVICE_UNAVAILABLE");
        response.setData(fallback);
        response.setTimestamp(LocalDateTime.now());
        
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(response);
    }
}

