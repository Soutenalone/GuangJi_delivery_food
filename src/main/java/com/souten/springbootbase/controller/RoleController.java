package com.souten.springbootbase.controller;

import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.service.PermissionService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;

@RestController
@RequestMapping("/api/role")
public class RoleController {

    @Resource
    private PermissionService permissionService;

    /**
     * 角色列表（需登录）
     */
    @GetMapping("/list")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'ORDER_ADMIN', 'GOODS_ADMIN')")
    public Result list() {
        return Result.success(permissionService.getRoleList());
    }
}
