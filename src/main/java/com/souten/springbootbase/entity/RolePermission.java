package com.souten.springbootbase.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 角色权限关联实体
 * 兼容两种数据库模式：
 *   - 旧模式：permission_key 列（格式 "module:action" 或 "module-action"）
 *   - 新模式：module + action 列
 * 优先使用新模式，回退到旧模式
 */
@Data
@Accessors(chain = true)
@TableName("role_permission")
public class RolePermission {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("role_id")
    private Long roleId;

    /**
     * 新模式：module 列
     */
    @TableField("module")
    private String module;

    /**
     * 新模式：action 列
     */
    @TableField("action")
    private String action;

    /**
     * 旧模式：permission_key 列（兼容）
     */
    @TableField("permission_key")
    private String permissionKey;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableLogic
    @TableField("deleted")
    private Integer deleted;

    /**
     * 获取权限标识（统一格式：module:action）
     * 优先从 module+action 读取，回退解析 permission_key
     */
    public String getPermissionIdentifier() {
        if (module != null && !module.isEmpty() && action != null && !action.isEmpty()) {
            return module + ":" + action;
        }
        if (permissionKey != null && !permissionKey.isEmpty()) {
            return permissionKey.replace("-", ":");
        }
        return "";
    }

    /**
     * 设置权限标识（同时写入 module+action 和 permission_key）
     */
    public void setPermissionIdentifier(String identifier) {
        if (identifier != null && !identifier.isEmpty()) {
            String normalized = identifier.replace("-", ":");
            String[] parts = normalized.split(":");
            if (parts.length == 2) {
                this.module = parts[0];
                this.action = parts[1];
                this.permissionKey = normalized;
            }
        }
    }
}
