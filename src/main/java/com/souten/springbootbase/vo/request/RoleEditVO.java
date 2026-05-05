package com.souten.springbootbase.vo.request;

import lombok.Data;

import jakarta.validation.constraints.NotNull;
import java.util.List;

@Data
public class RoleEditVO {

    @NotNull
    private Long id;

    private String roleName;

    private String description;

    private Integer status;

    private List<String> permissions;
}
