package com.blmis.common.config;

import org.keycloak.OAuth2Constants;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.KeycloakBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class KeycloakConfig {

    @Value("${keycloak.server-url}")
    private String serverUrl;

    @Value("${keycloak.realm}")
    private String realm;

    @Value("${keycloak.client-id}")
    private String clientId;

    @Value("${keycloak.client-secret:}")
    private String clientSecret;

    @Value("${keycloak.username:}")
    private String username;

    @Value("${keycloak.password:}")
    private String password;

    @Value("${keycloak.admin-realm:master}")
    private String adminRealm;

    @Value("${keycloak.admin-client-id:admin-cli}")
    private String adminClientId;

    @Bean
    public Keycloak keycloakAdminClient() {
        // Priority: Service account (client credentials) > Admin user (password grant)
        // If client secret is provided and no username, use service account
        // Otherwise, use admin credentials from master realm
        
        KeycloakBuilder builder = KeycloakBuilder.builder()
                .serverUrl(serverUrl);

        // Check if we should use service account (client credentials)
        boolean useServiceAccount = (username == null || username.isEmpty()) 
                && (clientSecret != null && !clientSecret.isEmpty());

        if (useServiceAccount) {
            // Use service account from the target realm (blmis)
            builder.realm(realm)
                    .clientId(clientId)
                    .clientSecret(clientSecret)
                    .grantType(OAuth2Constants.CLIENT_CREDENTIALS);
        } else if (username != null && !username.isEmpty() && password != null && !password.isEmpty()) {
            // Use admin credentials from master realm to get admin access
            // This allows accessing any realm including blmis
            builder.realm(adminRealm)
                    .clientId(adminClientId)
                    .clientSecret(clientSecret != null && !clientSecret.isEmpty() ? clientSecret : "")
                    .username(username)
                    .password(password)
                    .grantType(OAuth2Constants.PASSWORD);
        } else {
            // Fallback: try service account with target realm
            builder.realm(realm)
                    .clientId(clientId)
                    .clientSecret(clientSecret != null ? clientSecret : "")
                    .grantType(OAuth2Constants.CLIENT_CREDENTIALS);
        }

        return builder.build();
    }
}

