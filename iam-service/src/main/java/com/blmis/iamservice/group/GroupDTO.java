package com.blmis.iamservice.group.dto;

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
public class GroupDTO {
    private String id;
    private String name;
    private String path;
    private String realmName;
    private List<String> subGroups;
    private List<String> roles;
    private List<String> members;
    private Map<String, List<String>> attributes;
}

