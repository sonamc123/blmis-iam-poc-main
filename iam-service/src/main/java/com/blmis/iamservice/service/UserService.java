package com.blmis.iamservice.service;

import com.blmis.common.exception.ResourceNotFoundException;
import com.blmis.iamservice.dto.CreateUserRequest;
import com.blmis.iamservice.dto.UpdateUserRequest;
import com.blmis.iamservice.dto.UserDTO;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.RealmResource;
import org.keycloak.admin.client.resource.UserResource;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);
    private final Keycloak keycloak;

    @CacheEvict(value = "users", allEntries = true)
    public UserDTO createUser(String realmName, CreateUserRequest request) {
        log.info("Creating user: {} in realm: {}", request.getUsername(), realmName);
        
        RealmResource realm = keycloak.realm(realmName);
        UsersResource usersResource = realm.users();
        
        // Check if user already exists
        List<UserRepresentation> existingUsers = usersResource.search(request.getUsername(), true);
        if (!existingUsers.isEmpty()) {
            throw new IllegalArgumentException("User with username " + request.getUsername() + " already exists");
        }
        
        UserRepresentation user = new UserRepresentation();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setEnabled(request.getEnabled() != null ? request.getEnabled() : true);
        user.setEmailVerified(request.getEmailVerified() != null ? request.getEmailVerified() : false);
        
        if (request.getAttributes() != null) {
            user.setAttributes(request.getAttributes());
        }
        
        // Create user
        jakarta.ws.rs.core.Response response = usersResource.create(user);
        
        if (response.getStatus() != 201) {
            throw new RuntimeException("Failed to create user: " + response.getStatusInfo().getReasonPhrase());
        }
        
        String userId = response.getLocation().getPath().substring(response.getLocation().getPath().lastIndexOf('/') + 1);
        UserResource userResource = usersResource.get(userId);
        
        // Set password if provided
        if (request.getPassword() != null && !request.getPassword().isEmpty()) {
            CredentialRepresentation credential = new CredentialRepresentation();
            credential.setType(CredentialRepresentation.PASSWORD);
            credential.setValue(request.getPassword());
            credential.setTemporary(false);
            userResource.resetPassword(credential);
        }
        
        // Assign roles if provided
        if (request.getRoles() != null && !request.getRoles().isEmpty()) {
            List<RoleRepresentation> rolesToAssign = realm.roles().list().stream()
                    .filter(role -> request.getRoles().contains(role.getName()))
                    .collect(Collectors.toList());
            if (!rolesToAssign.isEmpty()) {
                userResource.roles().realmLevel().add(rolesToAssign);
            }
        }
        
        // Add to groups if provided
        if (request.getGroups() != null && !request.getGroups().isEmpty()) {
            request.getGroups().forEach(groupName -> {
                try {
                    realm.groups().groups().stream()
                            .filter(g -> g.getName().equals(groupName))
                            .findFirst()
                            .ifPresent(group -> userResource.joinGroup(group.getId()));
                } catch (Exception e) {
                    log.warn("Failed to add user to group {}: {}", groupName, e.getMessage());
                }
            });
        }
        
        return mapToDTO(userResource.toRepresentation());
    }

    @Cacheable(value = "users", key = "#realmName + '_' + #userId")
    public UserDTO getUserById(String realmName, String userId) {
        log.info("Fetching user: {} from realm: {}", userId, realmName);
        
        RealmResource realm = keycloak.realm(realmName);
        UserResource userResource = realm.users().get(userId);
        
        try {
            UserRepresentation user = userResource.toRepresentation();
            return mapToDTO(user);
        } catch (jakarta.ws.rs.NotFoundException e) {
            throw new ResourceNotFoundException("User not found with id: " + userId);
        }
    }

    @Cacheable(value = "users", key = "#realmName + '_username_' + #username")
    public UserDTO getUserByUsername(String realmName, String username) {
        log.info("Fetching user by username: {} from realm: {}", username, realmName);
        
        RealmResource realm = keycloak.realm(realmName);
        List<UserRepresentation> users = realm.users().search(username, true);
        
        if (users.isEmpty()) {
            throw new ResourceNotFoundException("User not found with username: " + username);
        }
        
        return mapToDTO(users.get(0));
    }

    public List<UserDTO> getAllUsers(String realmName, Integer first, Integer max) {
        log.info("Fetching all users from realm: {}", realmName);
        
        RealmResource realm = keycloak.realm(realmName);
        UsersResource usersResource = realm.users();
        
        List<UserRepresentation> users;
        if (first != null && max != null) {
            users = usersResource.list(first, max);
        } else {
            users = usersResource.list();
        }
        
        return users.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @CacheEvict(value = "users", allEntries = true)
    public UserDTO updateUser(String realmName, String userId, UpdateUserRequest request) {
        log.info("Updating user: {} in realm: {}", userId, realmName);
        
        RealmResource realm = keycloak.realm(realmName);
        UserResource userResource = realm.users().get(userId);
        
        UserRepresentation user = userResource.toRepresentation();
        
        if (request.getEmail() != null) {
            user.setEmail(request.getEmail());
        }
        if (request.getFirstName() != null) {
            user.setFirstName(request.getFirstName());
        }
        if (request.getLastName() != null) {
            user.setLastName(request.getLastName());
        }
        if (request.getEnabled() != null) {
            user.setEnabled(request.getEnabled());
        }
        if (request.getEmailVerified() != null) {
            user.setEmailVerified(request.getEmailVerified());
        }
        if (request.getAttributes() != null) {
            user.setAttributes(request.getAttributes());
        }
        
        userResource.update(user);
        
        // Update roles if provided
        if (request.getRoles() != null) {
            List<RoleRepresentation> currentRoles = userResource.roles().realmLevel().listAll();
            List<RoleRepresentation> allRoles = realm.roles().list();
            
            // Remove all current roles
            if (!currentRoles.isEmpty()) {
                userResource.roles().realmLevel().remove(currentRoles);
            }
            
            // Add new roles
            List<RoleRepresentation> rolesToAssign = allRoles.stream()
                    .filter(role -> request.getRoles().contains(role.getName()))
                    .collect(Collectors.toList());
            if (!rolesToAssign.isEmpty()) {
                userResource.roles().realmLevel().add(rolesToAssign);
            }
        }
        
        // Update groups if provided
        if (request.getGroups() != null) {
            List<org.keycloak.representations.idm.GroupRepresentation> currentGroups = userResource.groups();
            
            // Remove from all current groups
            currentGroups.forEach(group -> userResource.leaveGroup(group.getId()));
            
            // Add to new groups
            request.getGroups().forEach(groupName -> {
                realm.groups().groups().stream()
                        .filter(g -> g.getName().equals(groupName))
                        .findFirst()
                        .ifPresent(group -> userResource.joinGroup(group.getId()));
            });
        }
        
        return mapToDTO(userResource.toRepresentation());
    }

    @CacheEvict(value = "users", allEntries = true)
    public void deleteUser(String realmName, String userId) {
        log.info("Deleting user: {} from realm: {}", userId, realmName);
        
        RealmResource realm = keycloak.realm(realmName);
        UserResource userResource = realm.users().get(userId);
        
        try {
            userResource.remove();
        } catch (jakarta.ws.rs.NotFoundException e) {
            throw new ResourceNotFoundException("User not found with id: " + userId);
        }
    }

    @CacheEvict(value = "users", allEntries = true)
    public void resetPassword(String realmName, String userId, String newPassword, Boolean temporary) {
        log.info("Resetting password for user: {} in realm: {}", userId, realmName);
        
        RealmResource realm = keycloak.realm(realmName);
        UserResource userResource = realm.users().get(userId);
        
        CredentialRepresentation credential = new CredentialRepresentation();
        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(newPassword);
        credential.setTemporary(temporary != null ? temporary : false);
        
        userResource.resetPassword(credential);
    }

    @CacheEvict(value = "users", allEntries = true)
    public void addProgramsToUser(String realmName, String userId, List<String> programCodes) {
        log.info("Adding programs {} to user {} in realm: {}", programCodes, userId, realmName);
        
        RealmResource realm = keycloak.realm(realmName);
        UserResource userResource = realm.users().get(userId);
        UserRepresentation user = userResource.toRepresentation();
        
        Map<String, List<String>> attributes = user.getAttributes() != null ? user.getAttributes() : new HashMap<>();
        List<String> existingPrograms = attributes.getOrDefault("programs", new ArrayList<>());
        
        // Add new programs (avoid duplicates)
        programCodes.forEach(code -> {
            if (!existingPrograms.contains(code)) {
                existingPrograms.add(code);
            }
        });
        
        attributes.put("programs", existingPrograms);
        user.setAttributes(attributes);
        userResource.update(user);
    }

    @CacheEvict(value = "users", allEntries = true)
    public void removeProgramsFromUser(String realmName, String userId, List<String> programCodes) {
        log.info("Removing programs {} from user {} in realm: {}", programCodes, userId, realmName);
        
        RealmResource realm = keycloak.realm(realmName);
        UserResource userResource = realm.users().get(userId);
        UserRepresentation user = userResource.toRepresentation();
        
        Map<String, List<String>> attributes = user.getAttributes() != null ? user.getAttributes() : new HashMap<>();
        List<String> existingPrograms = attributes.getOrDefault("programs", new ArrayList<>());
        
        // Remove specified programs
        existingPrograms.removeAll(programCodes);
        
        if (existingPrograms.isEmpty()) {
            attributes.remove("programs");
        } else {
            attributes.put("programs", existingPrograms);
        }
        
        user.setAttributes(attributes);
        userResource.update(user);
    }

    @CacheEvict(value = "users", allEntries = true)
    public void addReportsToUser(String realmName, String userId, List<String> reportCodes) {
        log.info("Adding reports {} to user {} in realm: {}", reportCodes, userId, realmName);
        
        RealmResource realm = keycloak.realm(realmName);
        UserResource userResource = realm.users().get(userId);
        UserRepresentation user = userResource.toRepresentation();
        
        Map<String, List<String>> attributes = user.getAttributes() != null ? user.getAttributes() : new HashMap<>();
        List<String> existingReports = attributes.getOrDefault("reports", new ArrayList<>());
        
        // Add new reports (avoid duplicates)
        reportCodes.forEach(code -> {
            if (!existingReports.contains(code)) {
                existingReports.add(code);
            }
        });
        
        attributes.put("reports", existingReports);
        user.setAttributes(attributes);
        userResource.update(user);
    }

    @CacheEvict(value = "users", allEntries = true)
    public void removeReportsFromUser(String realmName, String userId, List<String> reportCodes) {
        log.info("Removing reports {} from user {} in realm: {}", reportCodes, userId, realmName);
        
        RealmResource realm = keycloak.realm(realmName);
        UserResource userResource = realm.users().get(userId);
        UserRepresentation user = userResource.toRepresentation();
        
        Map<String, List<String>> attributes = user.getAttributes() != null ? user.getAttributes() : new HashMap<>();
        List<String> existingReports = attributes.getOrDefault("reports", new ArrayList<>());
        
        // Remove specified reports
        existingReports.removeAll(reportCodes);
        
        if (existingReports.isEmpty()) {
            attributes.remove("reports");
        } else {
            attributes.put("reports", existingReports);
        }
        
        user.setAttributes(attributes);
        userResource.update(user);
    }

    public List<String> getUserPrograms(String realmName, String userId) {
        log.info("Fetching programs for user {} in realm: {}", userId, realmName);
        
        RealmResource realm = keycloak.realm(realmName);
        UserResource userResource = realm.users().get(userId);
        UserRepresentation user = userResource.toRepresentation();
        
        Map<String, List<String>> attributes = user.getAttributes();
        if (attributes == null || !attributes.containsKey("programs")) {
            return Collections.emptyList();
        }
        
        return attributes.get("programs");
    }

    public List<String> getUserReports(String realmName, String userId) {
        log.info("Fetching reports for user {} in realm: {}", userId, realmName);
        
        RealmResource realm = keycloak.realm(realmName);
        UserResource userResource = realm.users().get(userId);
        UserRepresentation user = userResource.toRepresentation();
        
        Map<String, List<String>> attributes = user.getAttributes();
        if (attributes == null || !attributes.containsKey("reports")) {
            return Collections.emptyList();
        }
        
        return attributes.get("reports");
    }

    private UserDTO mapToDTO(UserRepresentation user) {
        List<String> roles = user.getRealmRoles() != null ? user.getRealmRoles() : Collections.emptyList();
        List<String> groups = user.getGroups() != null ? 
                user.getGroups().stream().map(g -> g.substring(g.lastIndexOf('/') + 1)).collect(Collectors.toList()) :
                Collections.emptyList();
        
        return UserDTO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .enabled(user.isEnabled())
                .emailVerified(user.isEmailVerified())
                .roles(roles)
                .groups(groups)
                .attributes(user.getAttributes())
                .createdTimestamp(user.getCreatedTimestamp())
                .build();
    }
}
