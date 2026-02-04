package com.blmis.authservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NDIUserInfo {
    private String sub;
    private String email;
    private String givenName;
    private String familyName;
    private String name;
    private String phoneNumber;
    private Map<String, Object> attributes;
}

