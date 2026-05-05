package com.souten.springbootbase.vo.response;

import lombok.Data;

@Data
public class PermissionItemVO {
    private String permission;
    private String permissionName;
    private Boolean checked;
}
