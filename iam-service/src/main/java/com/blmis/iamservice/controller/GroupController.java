package com.blmis.iamservice.controller;

import com.blmis.common.dto.ApiResponse;
import com.blmis.iamservice.group.dto.GroupDTO;
import com.blmis.iamservice.service.GroupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/groups")
@RequiredArgsConstructor
@Tag(name = "Group Management", description = "Admin APIs for managing groups")
public class GroupController {

    private final GroupService groupService;

    @PostMapping
    @Operation(summary = "Create a new group")
    public ResponseEntity<ApiResponse<GroupDTO>> createGroup(
            @RequestParam String realmName,
            @Valid @RequestBody GroupDTO groupDTO) {
        GroupDTO group = groupService.createGroup(realmName, groupDTO);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Group created successfully", group));
    }

    @GetMapping("/{groupId}")
    @Operation(summary = "Get group by ID")
    public ResponseEntity<ApiResponse<GroupDTO>> getGroupById(
            @RequestParam String realmName,
            @PathVariable String groupId) {
        GroupDTO group = groupService.getGroupById(realmName, groupId);
        return ResponseEntity.ok(ApiResponse.success(group));
    }

    @GetMapping
    @Operation(summary = "Get all groups")
    public ResponseEntity<ApiResponse<List<GroupDTO>>> getAllGroups(
            @RequestParam String realmName) {
        List<GroupDTO> groups = groupService.getAllGroups(realmName);
        return ResponseEntity.ok(ApiResponse.success(groups));
    }

    @PutMapping("/{groupId}")
    @Operation(summary = "Update group")
    public ResponseEntity<ApiResponse<GroupDTO>> updateGroup(
            @RequestParam String realmName,
            @PathVariable String groupId,
            @Valid @RequestBody GroupDTO groupDTO) {
        GroupDTO group = groupService.updateGroup(realmName, groupId, groupDTO);
        return ResponseEntity.ok(ApiResponse.success("Group updated successfully", group));
    }

    @DeleteMapping("/{groupId}")
    @Operation(summary = "Delete group")
    public ResponseEntity<ApiResponse<Void>> deleteGroup(
            @RequestParam String realmName,
            @PathVariable String groupId) {
        groupService.deleteGroup(realmName, groupId);
        return ResponseEntity.ok(ApiResponse.success("Group deleted successfully", null));
    }

    @PostMapping("/{groupId}/members/{userId}")
    @Operation(summary = "Add user to group")
    public ResponseEntity<ApiResponse<Void>> addUserToGroup(
            @RequestParam String realmName,
            @PathVariable String groupId,
            @PathVariable String userId) {
        groupService.addUserToGroup(realmName, groupId, userId);
        return ResponseEntity.ok(ApiResponse.success("User added to group successfully", null));
    }

    @DeleteMapping("/{groupId}/members/{userId}")
    @Operation(summary = "Remove user from group")
    public ResponseEntity<ApiResponse<Void>> removeUserFromGroup(
            @RequestParam String realmName,
            @PathVariable String groupId,
            @PathVariable String userId) {
        groupService.removeUserFromGroup(realmName, groupId, userId);
        return ResponseEntity.ok(ApiResponse.success("User removed from group successfully", null));
    }

    @GetMapping("/{groupId}/members")
    @Operation(summary = "Get group members")
    public ResponseEntity<ApiResponse<List<String>>> getGroupMembers(
            @RequestParam String realmName,
            @PathVariable String groupId) {
        List<String> members = groupService.getGroupMembers(realmName, groupId);
        return ResponseEntity.ok(ApiResponse.success(members));
    }
}

