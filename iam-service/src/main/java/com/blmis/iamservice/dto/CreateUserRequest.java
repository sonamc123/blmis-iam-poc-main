package com.blmis.iamservice.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateUserRequest {
    @NotBlank(message = "Username is required")
    private String username;
    
    @Email(message = "Email must be valid")
    @NotBlank(message = "Email is required")
    private String email;
    
    private String firstName;
    private String lastName;
    private String password;
    private Boolean enabled;
    private Boolean emailVerified;
    private List<String> roles;
    private List<String> groups;
    private Map<String, List<String>> attributes;
    private String realmName;
}

