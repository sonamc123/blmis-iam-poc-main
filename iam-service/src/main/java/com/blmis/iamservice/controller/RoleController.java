package com.blmis.iamservice.controller;

import com.blmis.common.dto.ApiResponse;
import com.blmis.iamservice.role.dto.RoleDTO;
import com.blmis.iamservice.service.RoleService;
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
@RequestMapping("/roles")
@RequiredArgsConstructor
@Tag(name = "Role Management", description = "Admin APIs for managing roles")
public class RoleController {

    private final RoleService roleService;

    @PostMapping
    @Operation(summary = "Create a new role")
    public ResponseEntity<ApiResponse<RoleDTO>> createRole(
            @RequestParam String realmName,
            @Valid @RequestBody RoleDTO roleDTO) {
        RoleDTO role = roleService.createRole(realmName, roleDTO);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Role created successfully", role));
    }

    @GetMapping("/{roleName}")
    @Operation(summary = "Get role by name")
    public ResponseEntity<ApiResponse<RoleDTO>> getRoleByName(
            @RequestParam String realmName,
            @PathVariable String roleName) {
        RoleDTO role = roleService.getRoleByName(realmName, roleName);
        return ResponseEntity.ok(ApiResponse.success(role));
    }

    @GetMapping
    @Operation(summary = "Get all roles")
    public ResponseEntity<ApiResponse<List<RoleDTO>>> getAllRoles(
            @RequestParam String realmName) {
        List<RoleDTO> roles = roleService.getAllRoles(realmName);
        return ResponseEntity.ok(ApiResponse.success(roles));
    }

    @PutMapping("/{roleName}")
    @Operation(summary = "Update role")
    public ResponseEntity<ApiResponse<RoleDTO>> updateRole(
            @RequestParam String realmName,
            @PathVariable String roleName,
            @Valid @RequestBody RoleDTO roleDTO) {
        RoleDTO role = roleService.updateRole(realmName, roleName, roleDTO);
        return ResponseEntity.ok(ApiResponse.success("Role updated successfully", role));
    }

    @DeleteMapping("/{roleName}")
    @Operation(summary = "Delete role")
    public ResponseEntity<ApiResponse<Void>> deleteRole(
            @RequestParam String realmName,
            @PathVariable String roleName) {
        roleService.deleteRole(realmName, roleName);
        return ResponseEntity.ok(ApiResponse.success("Role deleted successfully", null));
    }

    @PostMapping("/{roleName}/composites")
    @Operation(summary = "Add composite roles")
    public ResponseEntity<ApiResponse<Void>> addCompositeRole(
            @RequestParam String realmName,
            @PathVariable String roleName,
            @RequestBody Map<String, List<String>> request) {
        List<String> compositeRoleNames = request.get("compositeRoleNames");
        roleService.addCompositeRole(realmName, roleName, compositeRoleNames);
        return ResponseEntity.ok(ApiResponse.success("Composite roles added successfully", null));
    }

    @DeleteMapping("/{roleName}/composites")
    @Operation(summary = "Remove composite roles")
    public ResponseEntity<ApiResponse<Void>> removeCompositeRole(
            @RequestParam String realmName,
            @PathVariable String roleName,
            @RequestBody Map<String, List<String>> request) {
        List<String> compositeRoleNames = request.get("compositeRoleNames");
        roleService.removeCompositeRole(realmName, roleName, compositeRoleNames);
        return ResponseEntity.ok(ApiResponse.success("Composite roles removed successfully", null));
    }
}

