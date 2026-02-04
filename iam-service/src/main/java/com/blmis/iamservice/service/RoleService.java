package com.blmis.iamservice.service;

import com.blmis.common.exception.ResourceNotFoundException;
import com.blmis.iamservice.role.dto.RoleDTO;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.RealmResource;
import org.keycloak.admin.client.resource.RoleResource;
import org.keycloak.admin.client.resource.RolesResource;
import org.keycloak.representations.idm.RoleRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RoleService {

    private static final Logger log = LoggerFactory.getLogger(RoleService.class);
    private final Keycloak keycloak;
    private final RestTemplate restTemplate = new RestTemplate();
    
    @Value("${keycloak.server-url}")
    private String keycloakServerUrl;
    
    @Value("${keycloak.admin-username:}")
    private String adminUsername;
    
    @Value("${keycloak.admin-password:}")
    private String adminPassword;

    @CacheEvict(value = "roles", allEntries = true)
    public RoleDTO createRole(String realmName, RoleDTO roleDTO) {
        log.info("Creating role: {} in realm: {}", roleDTO.getName(), realmName);
        
        RealmResource realm = keycloak.realm(realmName);
        RolesResource rolesResource = realm.roles();
        
        RoleRepresentation role = new RoleRepresentation();
        role.setName(roleDTO.getName());
        role.setDescription(roleDTO.getDescription());
        role.setComposite(roleDTO.getComposite() != null ? roleDTO.getComposite() : false);
        
        rolesResource.create(role);
        
        RoleRepresentation createdRole = rolesResource.get(roleDTO.getName()).toRepresentation();
        return mapToDTO(createdRole);
    }

    @Cacheable(value = "roles", key = "#realmName + '_' + #roleName")
    public RoleDTO getRoleByName(String realmName, String roleName) {
        log.info("Fetching role: {} from realm: {}", roleName, realmName);
        
        RealmResource realm = keycloak.realm(realmName);
        RolesResource rolesResource = realm.roles();
        
        try {
            RoleRepresentation role = rolesResource.get(roleName).toRepresentation();
            return mapToDTO(role);
        } catch (jakarta.ws.rs.NotFoundException e) {
            throw new ResourceNotFoundException("Role not found with name: " + roleName);
        }
    }

    @Cacheable(value = "roles", key = "#realmName + '_all'")
    public List<RoleDTO> getAllRoles(String realmName) {
        log.info("Fetching all roles from realm: {}", realmName);
        
        RealmResource realm = keycloak.realm(realmName);
        List<RoleRepresentation> roles = realm.roles().list();
        
        return roles.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @CacheEvict(value = "roles", allEntries = true)
    public RoleDTO updateRole(String realmName, String roleName, RoleDTO roleDTO) {
        log.info("Updating role: {} in realm: {}", roleName, realmName);
        
        RealmResource realm = keycloak.realm(realmName);
        RoleResource roleResource = realm.roles().get(roleName);
        
        RoleRepresentation role = roleResource.toRepresentation();
        
        if (roleDTO.getDescription() != null) {
            role.setDescription(roleDTO.getDescription());
        }
        
        roleResource.update(role);
        
        return mapToDTO(roleResource.toRepresentation());
    }

    @CacheEvict(value = "roles", allEntries = true)
    public void deleteRole(String realmName, String roleName) {
        log.info("Deleting role: {} from realm: {}", roleName, realmName);
        
        RealmResource realm = keycloak.realm(realmName);
        RoleResource roleResource = realm.roles().get(roleName);
        
        try {
            roleResource.remove();
        } catch (jakarta.ws.rs.NotFoundException e) {
            throw new ResourceNotFoundException("Role not found with name: " + roleName);
        }
    }

    @CacheEvict(value = "roles", allEntries = true)
    public void addCompositeRole(String realmName, String roleName, List<String> compositeRoleNames) {
        log.info("Adding composite roles to role: {} in realm: {}", roleName, realmName);
        
        RealmResource realm = keycloak.realm(realmName);
        RoleResource roleResource = realm.roles().get(roleName);
        
        List<RoleRepresentation> compositeRoles = realm.roles().list().stream()
                .filter(role -> compositeRoleNames.contains(role.getName()))
                .collect(Collectors.toList());
        
        if (!compositeRoles.isEmpty()) {
            roleResource.addComposites(compositeRoles);
        }
    }

    @CacheEvict(value = "roles", allEntries = true)
    public void removeCompositeRole(String realmName, String roleName, List<String> compositeRoleNames) {
        log.info("Removing composite roles from role: {} in realm: {}", roleName, realmName);
        
        // Use master realm admin credentials to make direct REST API call
        // This is needed because the Keycloak admin client doesn't support removing composites directly
        try {
            // Get admin access token from master realm
            String adminToken = getAdminAccessToken();
            
            // Get the role to find its ID
            RealmResource realm = keycloak.realm(realmName);
            RoleResource roleResource = realm.roles().get(roleName);
            RoleRepresentation role = roleResource.toRepresentation();
            
            // Get current composites to find the ones to remove
            if (role.getComposites() == null || role.getComposites().getRealm() == null || 
                role.getComposites().getRealm().isEmpty()) {
                log.info("Role {} has no composite roles to remove", roleName);
                return;
            }
            
            // Find roles to remove
            List<RoleRepresentation> compositeRoles = realm.roles().list().stream()
                    .filter(r -> compositeRoleNames.contains(r.getName()) && 
                            role.getComposites().getRealm().contains(r.getName()))
                    .collect(Collectors.toList());
            
            if (compositeRoles.isEmpty()) {
                log.info("No matching composite roles found to remove for role: {}", roleName);
                return;
            }
            
            // Build the request body with roles to remove
            String url = String.format("%s/admin/realms/%s/roles/%s/composites", 
                    keycloakServerUrl, realmName, roleName);
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(adminToken);
            
            HttpEntity<List<RoleRepresentation>> request = new HttpEntity<>(compositeRoles, headers);
            
            // Make DELETE request to remove composites
            ResponseEntity<Void> response = restTemplate.exchange(
                    url,
                    HttpMethod.DELETE,
                    request,
                    Void.class
            );
            
            if (response.getStatusCode().is2xxSuccessful()) {
                log.info("Successfully removed {} composite roles from role: {}", 
                        compositeRoles.size(), roleName);
            } else {
                throw new RuntimeException("Failed to remove composite roles. Status: " + 
                        response.getStatusCode());
            }
            
        } catch (Exception e) {
            log.error("Error removing composite roles: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to remove composite roles: " + e.getMessage(), e);
        }
    }
    
    /**
     * Get admin access token from master realm using admin credentials
     */
    private String getAdminAccessToken() {
        if (adminUsername == null || adminUsername.isEmpty() || 
            adminPassword == null || adminPassword.isEmpty()) {
            throw new RuntimeException("Admin credentials not configured. " +
                    "Please set keycloak.admin-username and keycloak.admin-password");
        }
        
        String tokenUrl = String.format("%s/realms/master/protocol/openid-connect/token", 
                keycloakServerUrl);
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        
        String body = String.format("username=%s&password=%s&grant_type=password&client_id=admin-cli",
                adminUsername, adminPassword);
        
        HttpEntity<String> request = new HttpEntity<>(body, headers);
        
        try {
            ResponseEntity<String> response = restTemplate.postForEntity(
                    tokenUrl, request, String.class);
            
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                ObjectMapper mapper = new ObjectMapper();
                JsonNode jsonNode = mapper.readTree(response.getBody());
                JsonNode accessTokenNode = jsonNode.get("access_token");
                
                if (accessTokenNode != null && !accessTokenNode.asText().isEmpty()) {
                    return accessTokenNode.asText();
                }
            }
            
            throw new RuntimeException("Failed to get admin access token. Status: " + 
                    response.getStatusCode() + ", Body: " + response.getBody());
        } catch (Exception e) {
            throw new RuntimeException("Error getting admin access token: " + e.getMessage(), e);
        }
    }

    private RoleDTO mapToDTO(RoleRepresentation role) {
        List<String> compositeRoles = Collections.emptyList();
        if (role.getComposites() != null && role.getComposites().getRealm() != null) {
            compositeRoles = new java.util.ArrayList<>(role.getComposites().getRealm());
        }
        
        // Check if it's a client role - client roles have containerId that is not the realm name
        // Realm roles typically have containerId matching the realm name or null
        boolean isClientRole = role.getContainerId() != null && 
                !role.getContainerId().equals(role.getName()); // Simplified check
        
        return RoleDTO.builder()
                .id(role.getId())
                .name(role.getName())
                .description(role.getDescription())
                .composite(role.isComposite())
                .clientRole(isClientRole)
                .containerId(role.getContainerId())
                .compositeRoles(compositeRoles)
                .build();
    }
}

