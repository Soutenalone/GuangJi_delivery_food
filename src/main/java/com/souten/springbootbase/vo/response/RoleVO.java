package com.souten.springbootbase.vo.response;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class RoleVO {
    private Long id;
    private String roleName;
    private String roleKey;
    private String description;
    private Integer status;
    private LocalDateTime createTime;
    private java.util.List<String> permissions;
}
