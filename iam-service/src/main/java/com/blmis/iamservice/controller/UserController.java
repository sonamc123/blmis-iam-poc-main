package com.blmis.iamservice.controller;

import com.blmis.common.dto.ApiResponse;
import com.blmis.iamservice.dto.CreateUserRequest;
import com.blmis.iamservice.dto.UpdateUserRequest;
import com.blmis.iamservice.dto.UserDTO;
import com.blmis.iamservice.service.UserService;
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
@RequestMapping("/users")
@RequiredArgsConstructor
@Tag(name = "User Management", description = "Admin APIs for managing users")
public class UserController {

    private final UserService userService;

    @PostMapping
    @Operation(summary = "Create a new user")
    public ResponseEntity<ApiResponse<UserDTO>> createUser(
            @RequestParam String realmName,
            @Valid @RequestBody CreateUserRequest request) {
        UserDTO user = userService.createUser(realmName, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("User created successfully", user));
    }

    @GetMapping("/{userId}")
    @Operation(summary = "Get user by ID")
    public ResponseEntity<ApiResponse<UserDTO>> getUserById(
            @RequestParam String realmName,
            @PathVariable String userId) {
        UserDTO user = userService.getUserById(realmName, userId);
        return ResponseEntity.ok(ApiResponse.success(user));
    }

    @GetMapping("/username/{username}")
    @Operation(summary = "Get user by username")
    public ResponseEntity<ApiResponse<UserDTO>> getUserByUsername(
            @RequestParam String realmName,
            @PathVariable String username) {
        UserDTO user = userService.getUserByUsername(realmName, username);
        return ResponseEntity.ok(ApiResponse.success(user));
    }

    @GetMapping
    @Operation(summary = "Get all users")
    public ResponseEntity<ApiResponse<List<UserDTO>>> getAllUsers(
            @RequestParam String realmName,
            @RequestParam(required = false) Integer first,
            @RequestParam(required = false) Integer max) {
        List<UserDTO> users = userService.getAllUsers(realmName, first, max);
        return ResponseEntity.ok(ApiResponse.success(users));
    }

    @PutMapping("/{userId}")
    @Operation(summary = "Update user")
    public ResponseEntity<ApiResponse<UserDTO>> updateUser(
            @RequestParam String realmName,
            @PathVariable String userId,
            @Valid @RequestBody UpdateUserRequest request) {
        UserDTO user = userService.updateUser(realmName, userId, request);
        return ResponseEntity.ok(ApiResponse.success("User updated successfully", user));
    }

    @DeleteMapping("/{userId}")
    @Operation(summary = "Delete user")
    public ResponseEntity<ApiResponse<Void>> deleteUser(
            @RequestParam String realmName,
            @PathVariable String userId) {
        userService.deleteUser(realmName, userId);
        return ResponseEntity.ok(ApiResponse.success("User deleted successfully", null));
    }

    @PostMapping("/{userId}/reset-password")
    @Operation(summary = "Reset user password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @RequestParam String realmName,
            @PathVariable String userId,
            @RequestBody Map<String, Object> request) {
        String newPassword = (String) request.get("newPassword");
        Boolean temporary = request.get("temporary") != null ? 
                Boolean.parseBoolean(request.get("temporary").toString()) : false;
        userService.resetPassword(realmName, userId, newPassword, temporary);
        return ResponseEntity.ok(ApiResponse.success("Password reset successfully", null));
    }

    @PostMapping("/{userId}/programs")
    @Operation(summary = "Add program codes to user")
    public ResponseEntity<ApiResponse<Void>> addProgramsToUser(
            @RequestParam String realmName,
            @PathVariable String userId,
            @RequestBody Map<String, List<String>> request) {
        List<String> programCodes = request.get("programCodes");
        userService.addProgramsToUser(realmName, userId, programCodes);
        return ResponseEntity.ok(ApiResponse.success("Programs added successfully", null));
    }

    @DeleteMapping("/{userId}/programs")
    @Operation(summary = "Remove program codes from user")
    public ResponseEntity<ApiResponse<Void>> removeProgramsFromUser(
            @RequestParam String realmName,
            @PathVariable String userId,
            @RequestBody Map<String, List<String>> request) {
        List<String> programCodes = request.get("programCodes");
        userService.removeProgramsFromUser(realmName, userId, programCodes);
        return ResponseEntity.ok(ApiResponse.success("Programs removed successfully", null));
    }

    @GetMapping("/{userId}/programs")
    @Operation(summary = "Get user program codes")
    public ResponseEntity<ApiResponse<List<String>>> getUserPrograms(
            @RequestParam String realmName,
            @PathVariable String userId) {
        List<String> programs = userService.getUserPrograms(realmName, userId);
        return ResponseEntity.ok(ApiResponse.success(programs));
    }

    @PostMapping("/{userId}/reports")
    @Operation(summary = "Add report codes to user")
    public ResponseEntity<ApiResponse<Void>> addReportsToUser(
            @RequestParam String realmName,
            @PathVariable String userId,
            @RequestBody Map<String, List<String>> request) {
        List<String> reportCodes = request.get("reportCodes");
        userService.addReportsToUser(realmName, userId, reportCodes);
        return ResponseEntity.ok(ApiResponse.success("Reports added successfully", null));
    }

    @DeleteMapping("/{userId}/reports")
    @Operation(summary = "Remove report codes from user")
    public ResponseEntity<ApiResponse<Void>> removeReportsFromUser(
            @RequestParam String realmName,
            @PathVariable String userId,
            @RequestBody Map<String, List<String>> request) {
        List<String> reportCodes = request.get("reportCodes");
        userService.removeReportsFromUser(realmName, userId, reportCodes);
        return ResponseEntity.ok(ApiResponse.success("Reports removed successfully", null));
    }

    @GetMapping("/{userId}/reports")
    @Operation(summary = "Get user report codes")
    public ResponseEntity<ApiResponse<List<String>>> getUserReports(
            @RequestParam String realmName,
            @PathVariable String userId) {
        List<String> reports = userService.getUserReports(realmName, userId);
        return ResponseEntity.ok(ApiResponse.success(reports));
    }
}

