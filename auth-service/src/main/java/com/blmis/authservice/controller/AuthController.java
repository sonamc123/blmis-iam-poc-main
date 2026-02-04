package com.blmis.authservice.controller;

import com.blmis.authservice.dto.*;
import com.blmis.authservice.service.AuthService;
import com.blmis.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Authentication APIs for NDI login, signup, token management")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    @Operation(summary = "Login with username and password")
    public ResponseEntity<ApiResponse<TokenResponse>> login(@Valid @RequestBody LoginRequest request) {
        TokenResponse response = authService.login(request);
        return ResponseEntity.ok(ApiResponse.success("Login successful", response));
    }

    @GetMapping("/oauth2/authorize/ndi")
    @Operation(summary = "Initiate NDI OAuth 2.0 flow")
    public ResponseEntity<Void> initiateNDILogin() {
        // Redirect to NDI authorization endpoint
        // This should redirect to NDI OAuth authorization URL
        return ResponseEntity.status(HttpStatus.FOUND).build();
    }

    @GetMapping("/oauth2/callback/ndi")
    @Operation(summary = "NDI OAuth 2.0 callback")
    public ResponseEntity<ApiResponse<TokenResponse>> handleNDICallback(
            @RequestParam String code,
            @RequestParam(required = false) String state) {
        TokenResponse response = authService.loginWithNDI(code, state);
        return ResponseEntity.ok(ApiResponse.success("NDI login successful", response));
    }

    @PostMapping("/signup/ndi")
    @Operation(summary = "Signup via NDI (first-time user registration)")
    public ResponseEntity<ApiResponse<TokenResponse>> signupWithNDI(@RequestParam String code) {
        // NDI signup is handled in loginWithNDI - if user doesn't exist, create them
        TokenResponse response = authService.loginWithNDI(code, null);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("User created and authenticated successfully", response));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh access token")
    public ResponseEntity<ApiResponse<TokenResponse>> refreshToken(@Valid @RequestBody RefreshTokenRequest request) {
        TokenResponse response = authService.refreshToken(request);
        return ResponseEntity.ok(ApiResponse.success("Token refreshed successfully", response));
    }

    @PostMapping("/password/forgot")
    @Operation(summary = "Request password reset")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request);
        return ResponseEntity.ok(ApiResponse.success("Password reset email sent", null));
    }

    @PostMapping("/password/reset")
    @Operation(summary = "Reset password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ResponseEntity.ok(ApiResponse.success("Password reset successfully", null));
    }
}

