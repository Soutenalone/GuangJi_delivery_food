package com.souten.springbootbase.vo.request;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;

@Data
public class RoleAddVO {

    @NotBlank
    private String roleName;

    @NotBlank
    private String roleKey;

    private String description;
}
