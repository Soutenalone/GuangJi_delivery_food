package com.souten.springbootbase.vo.response;

import lombok.Data;

import java.util.List;

@Data
public class PermissionModuleVO {
    private String module;
    private String moduleName;
    private List<PermissionItemVO> permissions;
}
