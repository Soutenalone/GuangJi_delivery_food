package com.souten.springbootbase.controller;

import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.service.PermissionService;
import com.souten.springbootbase.vo.request.RoleAddVO;
import com.souten.springbootbase.vo.request.RoleEditVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;

/**
 * 权限管理 Controller
 */
@RestController
@RequestMapping("/api/permissions")
public class PermissionsController {

    private static final Logger log = LoggerFactory.getLogger(PermissionsController.class);

    @Resource
    private PermissionService permissionService;

    /**
     * 角色列表
     * 权限：ADMIN
     */
    @GetMapping("/roles")
    public Result roles() {
        return Result.success(permissionService.getRoleList());
    }

    /**
     * 新增角色
     * 权限：ADMIN / SUPER_ADMIN
     */
    @PostMapping("/roles/add")
    public Result addRole(@Valid @RequestBody RoleAddVO vo) {
        permissionService.addRole(vo);
        log.info("新增角色: name={}, key={}", vo.getRoleName(), vo.getRoleKey());
        return Result.success();
    }

    /**
     * 编辑角色
     * 权限：ADMIN / SUPER_ADMIN
     */
    @PutMapping("/roles/edit")
    public Result editRole(@Valid @RequestBody RoleEditVO vo) {
        permissionService.editRole(vo);
        log.info("编辑角色: id={}", vo.getId());
        return Result.success();
    }

    /**
     * 删除角色
     * 权限：SUPER_ADMIN
     */
    @DeleteMapping("/roles/{id}")
    public Result deleteRole(@PathVariable Long id) {
        permissionService.deleteRole(id);
        log.info("删除角色: id={}", id);
        return Result.success();
    }

    /**
     * 权限树
     * 权限：ADMIN
     */
    @GetMapping("/tree")
    public Result tree() {
        return Result.success(permissionService.getPermissionTree());
    }
}
