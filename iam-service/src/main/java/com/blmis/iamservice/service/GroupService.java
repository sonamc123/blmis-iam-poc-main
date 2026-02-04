package com.blmis.iamservice.service;

import com.blmis.common.exception.ResourceNotFoundException;
import com.blmis.iamservice.group.dto.GroupDTO;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.GroupResource;
import org.keycloak.admin.client.resource.GroupsResource;
import org.keycloak.admin.client.resource.RealmResource;
import org.keycloak.representations.idm.GroupRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GroupService {

    private static final Logger log = LoggerFactory.getLogger(GroupService.class);
    private final Keycloak keycloak;

    @CacheEvict(value = "groups", allEntries = true)
    public GroupDTO createGroup(String realmName, GroupDTO groupDTO) {
        log.info("Creating group: {} in realm: {}", groupDTO.getName(), realmName);
        
        RealmResource realm = keycloak.realm(realmName);
        GroupsResource groupsResource = realm.groups();
        
        GroupRepresentation group = new GroupRepresentation();
        group.setName(groupDTO.getName());
        if (groupDTO.getAttributes() != null) {
            group.setAttributes(groupDTO.getAttributes());
        }
        
        jakarta.ws.rs.core.Response response = groupsResource.add(group);
        
        if (response.getStatus() != 201) {
            throw new RuntimeException("Failed to create group: " + response.getStatusInfo().getReasonPhrase());
        }
        
        String groupId = response.getLocation().getPath().substring(response.getLocation().getPath().lastIndexOf('/') + 1);
        GroupResource groupResource = groupsResource.group(groupId);
        
        return mapToDTO(groupResource.toRepresentation(), realmName);
    }

    @Cacheable(value = "groups", key = "#realmName + '_' + #groupId")
    public GroupDTO getGroupById(String realmName, String groupId) {
        log.info("Fetching group: {} from realm: {}", groupId, realmName);
        
        RealmResource realm = keycloak.realm(realmName);
        GroupResource groupResource = realm.groups().group(groupId);
        
        try {
            GroupRepresentation group = groupResource.toRepresentation();
            return mapToDTO(group, realmName);
        } catch (jakarta.ws.rs.NotFoundException e) {
            throw new ResourceNotFoundException("Group not found with id: " + groupId);
        }
    }

    @Cacheable(value = "groups", key = "#realmName + '_all'")
    public List<GroupDTO> getAllGroups(String realmName) {
        log.info("Fetching all groups from realm: {}", realmName);
        
        RealmResource realm = keycloak.realm(realmName);
        List<GroupRepresentation> groups = realm.groups().groups();
        
        return groups.stream()
                .map(g -> mapToDTO(g, realmName))
                .collect(Collectors.toList());
    }

    @CacheEvict(value = "groups", allEntries = true)
    public GroupDTO updateGroup(String realmName, String groupId, GroupDTO groupDTO) {
        log.info("Updating group: {} in realm: {}", groupId, realmName);
        
        RealmResource realm = keycloak.realm(realmName);
        GroupResource groupResource = realm.groups().group(groupId);
        
        GroupRepresentation group = groupResource.toRepresentation();
        
        if (groupDTO.getName() != null) {
            group.setName(groupDTO.getName());
        }
        if (groupDTO.getAttributes() != null) {
            group.setAttributes(groupDTO.getAttributes());
        }
        
        groupResource.update(group);
        
        return mapToDTO(groupResource.toRepresentation(), realmName);
    }

    @CacheEvict(value = "groups", allEntries = true)
    public void deleteGroup(String realmName, String groupId) {
        log.info("Deleting group: {} from realm: {}", groupId, realmName);
        
        RealmResource realm = keycloak.realm(realmName);
        GroupResource groupResource = realm.groups().group(groupId);
        
        try {
            groupResource.remove();
        } catch (jakarta.ws.rs.NotFoundException e) {
            throw new ResourceNotFoundException("Group not found with id: " + groupId);
        }
    }

    @CacheEvict(value = "groups", allEntries = true)
    public void addUserToGroup(String realmName, String groupId, String userId) {
        log.info("Adding user {} to group {} in realm: {}", userId, groupId, realmName);
        
        RealmResource realm = keycloak.realm(realmName);
        UserRepresentation user = realm.users().get(userId).toRepresentation();
        GroupResource groupResource = realm.groups().group(groupId);
        groupResource.members().add(user);
    }

    @CacheEvict(value = "groups", allEntries = true)
    public void removeUserFromGroup(String realmName, String groupId, String userId) {
        log.info("Removing user {} from group {} in realm: {}", userId, groupId, realmName);
        
        RealmResource realm = keycloak.realm(realmName);
        GroupResource groupResource = realm.groups().group(groupId);
        groupResource.members().remove(userId);
    }

    @Cacheable(value = "groups", key = "#realmName + '_' + #groupId + '_members'")
    public List<String> getGroupMembers(String realmName, String groupId) {
        log.info("Fetching members of group {} from realm: {}", groupId, realmName);
        
        RealmResource realm = keycloak.realm(realmName);
        GroupResource groupResource = realm.groups().group(groupId);
        
        List<UserRepresentation> members = groupResource.members();
        return members.stream()
                .map(UserRepresentation::getId)
                .collect(Collectors.toList());
    }

    private GroupDTO mapToDTO(GroupRepresentation group, String realmName) {
        List<String> subGroups = group.getSubGroups() != null ?
                group.getSubGroups().stream().map(GroupRepresentation::getName).collect(Collectors.toList()) :
                Collections.emptyList();
        
        List<String> roles = group.getRealmRoles() != null ? group.getRealmRoles() : Collections.emptyList();
        
        return GroupDTO.builder()
                .id(group.getId())
                .name(group.getName())
                .path(group.getPath())
                .realmName(realmName)
                .subGroups(subGroups)
                .roles(roles)
                .attributes(group.getAttributes())
                .build();
    }
}

