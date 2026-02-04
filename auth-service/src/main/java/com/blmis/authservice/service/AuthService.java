package com.blmis.authservice.service;

import com.blmis.authservice.config.KeycloakConfig;
import com.blmis.authservice.dto.*;
import com.blmis.common.exception.BadRequestException;
import com.blmis.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.keycloak.OAuth2Constants;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.KeycloakBuilder;
import org.keycloak.admin.client.resource.RealmResource;
import org.keycloak.admin.client.resource.UserResource;
import org.keycloak.representations.AccessTokenResponse;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private final KeycloakConfig keycloakConfig;
    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${keycloak.realm:blmis}")
    private String realmName;

    public TokenResponse login(LoginRequest request) {
        log.info("Login attempt for username: {}", request.getUsername());
        
        String clientId = request.getClientId() != null ? request.getClientId() : keycloakConfig.getClientId();
        
        try {
            // Get admin client to verify user exists
            Keycloak adminKeycloak = getAdminKeycloak();
            RealmResource realm = adminKeycloak.realm(realmName);
            
            // Verify user exists and is enabled
            List<UserRepresentation> users = realm.users().search(request.getUsername(), true);
            if (users.isEmpty()) {
                users = realm.users().searchByEmail(request.getUsername(), true);
            }
            if (users.isEmpty()) {
                throw new ResourceNotFoundException("User not found");
            }
            
            UserRepresentation user = users.get(0);
            if (!user.isEnabled()) {
                throw new BadRequestException("User account is disabled");
            }
            
            // Check if password update is required
            boolean requiresPasswordUpdate = user.getRequiredActions() != null && 
                    user.getRequiredActions().contains("UPDATE_PASSWORD");
            
            // Get client secret (in production, this should be stored securely)
            String clientSecret = getClientSecret(clientId);
            
            // Create user Keycloak instance for login
            Keycloak userKeycloak = KeycloakBuilder.builder()
                    .serverUrl(keycloakConfig.getServerUrl())
                    .realm(realmName)
                    .clientId(clientId)
                    .clientSecret(clientSecret)
                    .grantType(OAuth2Constants.PASSWORD)
                    .username(request.getUsername())
                    .password(request.getPassword())
                    .build();
            
            // Get token
            AccessTokenResponse tokenResponse = userKeycloak.tokenManager().getAccessToken();
            
            return TokenResponse.builder()
                    .accessToken(tokenResponse.getToken())
                    .refreshToken(tokenResponse.getRefreshToken())
                    .tokenType(tokenResponse.getTokenType())
                    .expiresIn(tokenResponse.getExpiresIn())
                    .refreshExpiresIn(tokenResponse.getRefreshExpiresIn())
                    .requiresPasswordUpdate(requiresPasswordUpdate)
                    .message(requiresPasswordUpdate ? "Please update your temporary password" : null)
                    .build();
                    
        } catch (Exception e) {
            log.error("Login failed: {}", e.getMessage());
            if (e.getMessage().contains("Invalid user credentials")) {
                throw new BadRequestException("Invalid username or password");
            }
            throw new BadRequestException("Login failed: " + e.getMessage());
        }
    }

    public TokenResponse loginWithNDI(String authorizationCode, String state) {
        log.info("NDI login with authorization code");
        
        try {
            // Exchange authorization code for NDI token
            NDIUserInfo ndiUserInfo = exchangeNDICodeForUserInfo(authorizationCode);
            
            // Check if user exists in Keycloak
            Keycloak adminKeycloak = getAdminKeycloak();
            RealmResource realm = adminKeycloak.realm(realmName);
            
            List<UserRepresentation> users = realm.users().searchByEmail(ndiUserInfo.getEmail(), true);
            UserRepresentation user;
            
            if (users.isEmpty()) {
                // First-time user - create user in Keycloak
                log.info("Creating new user from NDI: {}", ndiUserInfo.getEmail());
                user = createUserFromNDI(realm, ndiUserInfo);
            } else {
                user = users.get(0);
                if (!user.isEnabled()) {
                    throw new BadRequestException("User account is disabled");
                }
            }
            
            // Generate Keycloak token for the user
            String clientId = keycloakConfig.getClientId();
            String clientSecret = getClientSecret(clientId);
            
            // Use service account or direct grant to get token
            Keycloak userKeycloak = KeycloakBuilder.builder()
                    .serverUrl(keycloakConfig.getServerUrl())
                    .realm(realmName)
                    .clientId(clientId)
                    .clientSecret(clientSecret)
                    .grantType(OAuth2Constants.PASSWORD)
                    .username(user.getUsername())
                    .password("") // Password not needed for NDI-authenticated users
                    .build();
            
            // Note: For NDI users, you might need to use a different grant type
            // This is a placeholder - actual implementation depends on NDI integration details
            
            AccessTokenResponse tokenResponse = userKeycloak.tokenManager().getAccessToken();
            
            return TokenResponse.builder()
                    .accessToken(tokenResponse.getToken())
                    .refreshToken(tokenResponse.getRefreshToken())
                    .tokenType(tokenResponse.getTokenType())
                    .expiresIn(tokenResponse.getExpiresIn())
                    .refreshExpiresIn(tokenResponse.getRefreshExpiresIn())
                    .requiresPasswordUpdate(false)
                    .build();
                    
        } catch (Exception e) {
            log.error("NDI login failed: {}", e.getMessage());
            throw new BadRequestException("NDI login failed: " + e.getMessage());
        }
    }

    public TokenResponse refreshToken(RefreshTokenRequest request) {
        log.info("Refreshing token");
        
        String clientId = request.getClientId() != null ? request.getClientId() : keycloakConfig.getClientId();
        String clientSecret = getClientSecret(clientId);
        
        try {
            String tokenUrl = keycloakConfig.getServerUrl() + "/realms/" + realmName + "/protocol/openid-connect/token";
            
            MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
            formData.add("grant_type", "refresh_token");
            formData.add("client_id", clientId);
            formData.add("client_secret", clientSecret);
            formData.add("refresh_token", request.getRefreshToken());
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            
            HttpEntity<MultiValueMap<String, String>> httpEntity = new HttpEntity<>(formData, headers);
            ResponseEntity<AccessTokenResponse> response = restTemplate.exchange(
                    tokenUrl,
                    HttpMethod.POST,
                    httpEntity,
                    AccessTokenResponse.class
            );
            
            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                AccessTokenResponse tokenResponse = response.getBody();
                return TokenResponse.builder()
                        .accessToken(tokenResponse.getToken())
                        .refreshToken(tokenResponse.getRefreshToken())
                        .tokenType(tokenResponse.getTokenType())
                        .expiresIn(tokenResponse.getExpiresIn())
                        .refreshExpiresIn(tokenResponse.getRefreshExpiresIn())
                        .requiresPasswordUpdate(false)
                        .build();
            }
            
            throw new BadRequestException("Token refresh failed");
            
        } catch (Exception e) {
            log.error("Token refresh failed: {}", e.getMessage());
            throw new BadRequestException("Token refresh failed: " + e.getMessage());
        }
    }

    public void forgotPassword(ForgotPasswordRequest request) {
        log.info("Forgot password request for: {}", request.getUsername());
        
        Keycloak adminKeycloak = getAdminKeycloak();
        RealmResource realm = adminKeycloak.realm(realmName);
        
        // Find user
        UserRepresentation user = null;
        if (request.getEmail() != null && !request.getEmail().isEmpty()) {
            List<UserRepresentation> users = realm.users().searchByEmail(request.getEmail(), true);
            if (!users.isEmpty() && users.get(0).getEmail().equalsIgnoreCase(request.getEmail())) {
                user = users.get(0);
            }
        }
        
        if (user == null && request.getUsername() != null) {
            List<UserRepresentation> users = realm.users().search(request.getUsername(), true);
            if (!users.isEmpty()) {
                user = users.get(0);
            }
        }
        
        if (user == null) {
            throw new ResourceNotFoundException("User not found");
        }
        
        if (user.getEmail() == null || user.getEmail().isEmpty()) {
            throw new BadRequestException("User does not have an email address");
        }
        
        // Generate temporary password
        String tempPassword = UUID.randomUUID().toString();
        
        // Update password
        UserResource userResource = realm.users().get(user.getId());
        CredentialRepresentation credential = new CredentialRepresentation();
        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(tempPassword);
        credential.setTemporary(true);
        userResource.resetPassword(credential);
        
        // Add UPDATE_PASSWORD required action
        user.getRequiredActions().add("UPDATE_PASSWORD");
        userResource.update(user);
        
        // Send email (implement email service)
        sendPasswordResetEmail(user.getEmail(), tempPassword, user.getUsername());
        
        log.info("Temporary password sent to: {}", user.getEmail());
    }

    public void resetPassword(ResetPasswordRequest request) {
        log.info("Password reset request for: {}", request.getUsername());
        
        Keycloak adminKeycloak = getAdminKeycloak();
        RealmResource realm = adminKeycloak.realm(realmName);
        
        // Find user
        List<UserRepresentation> users = realm.users().search(request.getUsername(), true);
        if (users.isEmpty()) {
            throw new ResourceNotFoundException("User not found");
        }
        
        UserResource userResource = realm.users().get(users.get(0).getId());
        
        // Update password
        CredentialRepresentation credential = new CredentialRepresentation();
        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(request.getNewPassword());
        credential.setTemporary(false);
        userResource.resetPassword(credential);
        
        // Remove UPDATE_PASSWORD required action if present
        UserRepresentation user = userResource.toRepresentation();
        if (user.getRequiredActions() != null && user.getRequiredActions().contains("UPDATE_PASSWORD")) {
            user.getRequiredActions().remove("UPDATE_PASSWORD");
            userResource.update(user);
        }
        
        log.info("Password reset successful for: {}", request.getUsername());
    }

    private Keycloak getAdminKeycloak() {
        return KeycloakBuilder.builder()
                .serverUrl(keycloakConfig.getServerUrl())
                .realm(keycloakConfig.getAdminRealm())
                .clientId(keycloakConfig.getAdminClientId())
                .username(keycloakConfig.getAdminUsername())
                .password(keycloakConfig.getAdminPassword())
                .grantType(OAuth2Constants.PASSWORD)
                .build();
    }

    private String getClientSecret(String clientId) {
        // In production, retrieve from secure storage (Vault, Secrets Manager, etc.)
        // For now, use configured secret
        return keycloakConfig.getClientSecret();
    }

    private NDIUserInfo exchangeNDICodeForUserInfo(String authorizationCode) {
        // Placeholder - implement actual NDI OAuth 2.0 token exchange
        // This should:
        // 1. Exchange authorization code for access token
        // 2. Call NDI user info endpoint
        // 3. Map NDI user info to NDIUserInfo DTO
        
        log.warn("NDI token exchange not implemented - placeholder");
        throw new UnsupportedOperationException("NDI integration not yet implemented");
    }

    private UserRepresentation createUserFromNDI(RealmResource realm, NDIUserInfo ndiUserInfo) {
        UserRepresentation user = new UserRepresentation();
        user.setUsername(ndiUserInfo.getEmail()); // Use email as username
        user.setEmail(ndiUserInfo.getEmail());
        user.setFirstName(ndiUserInfo.getGivenName());
        user.setLastName(ndiUserInfo.getFamilyName());
        user.setEnabled(true);
        user.setEmailVerified(true);
        
        // Set NDI sub as user attribute
        Map<String, List<String>> attributes = new HashMap<>();
        attributes.put("ndi_sub", Collections.singletonList(ndiUserInfo.getSub()));
        user.setAttributes(attributes);
        
        jakarta.ws.rs.core.Response response = realm.users().create(user);
        if (response.getStatus() != 201) {
            throw new BadRequestException("Failed to create user: " + response.getStatusInfo().getReasonPhrase());
        }
        
        String userId = response.getLocation().getPath().substring(response.getLocation().getPath().lastIndexOf('/') + 1);
        return realm.users().get(userId).toRepresentation();
    }

    private void sendPasswordResetEmail(String email, String tempPassword, String username) {
        // Implement email sending
        log.info("Sending password reset email to: {} with temp password", email);
        // TODO: Implement email service
    }
}

