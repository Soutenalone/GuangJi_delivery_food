package com.souten.springbootbase.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.souten.springbootbase.common.CustomException;
import com.souten.springbootbase.common.enums.ResultCodeEnum;
import com.souten.springbootbase.entity.Role;
import com.souten.springbootbase.entity.RolePermission;
import com.souten.springbootbase.mapper.RoleMapper;
import com.souten.springbootbase.mapper.RolePermissionMapper;
import com.souten.springbootbase.service.PermissionService;
import com.souten.springbootbase.vo.request.RoleAddVO;
import com.souten.springbootbase.vo.request.RoleEditVO;
import com.souten.springbootbase.vo.response.PermissionItemVO;
import com.souten.springbootbase.vo.response.PermissionModuleVO;
import com.souten.springbootbase.vo.response.PermissionTreeVO;
import com.souten.springbootbase.vo.response.RoleVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 权限 Service 实现
 * 权限标识格式：module:action（如 goods:view、order:add）
 */
@Service
public class PermissionServiceImpl implements PermissionService {

    private static final Logger log = LoggerFactory.getLogger(PermissionServiceImpl.class);

    @Resource
    private RoleMapper roleMapper;

    @Resource
    private RolePermissionMapper rolePermissionMapper;

    /**
     * SUPER_ADMIN 角色ID，禁止修改/删除
     */
    private static final Long SUPER_ADMIN_ROLE_ID = 1L;

    @Override
    public List<RoleVO> getRoleList() {
        LambdaQueryWrapper<Role> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Role::getDeleted, 0);
        queryWrapper.orderByAsc(Role::getId);
        List<Role> roles = roleMapper.selectList(queryWrapper);
        List<RoleVO> voList = new ArrayList<>();
        for (Role role : roles) {
            RoleVO vo = new RoleVO();
            vo.setId(role.getId());
            vo.setRoleName(role.getRoleName());
            vo.setRoleKey(role.getRoleKey());
            vo.setDescription(role.getDescription());
            vo.setStatus(role.getStatus());
            vo.setCreateTime(role.getCreateTime());

            // 查询角色权限（新格式：module:action）
            LambdaQueryWrapper<RolePermission> rpWrapper = new LambdaQueryWrapper<>();
            rpWrapper.eq(RolePermission::getRoleId, role.getId())
                     .eq(RolePermission::getDeleted, 0);
            List<RolePermission> rolePerms = rolePermissionMapper.selectList(rpWrapper);
            List<String> permStrings = new ArrayList<>();
            for (RolePermission rp : rolePerms) {
                permStrings.add(rp.getPermissionIdentifier());
            }
            vo.setPermissions(permStrings);
            voList.add(vo);
        }
        return voList;
    }

    @Override
    public void addRole(RoleAddVO vo) {
        Role role = new Role();
        role.setRoleName(vo.getRoleName());
        role.setRoleKey(vo.getRoleKey());
        role.setDescription(vo.getDescription());
        role.setStatus(1);
        role.setCreateTime(LocalDateTime.now());
        role.setUpdateTime(LocalDateTime.now());
        roleMapper.insert(role);
        log.info("新增角色: name={}, key={}", vo.getRoleName(), vo.getRoleKey());
    }

    @Override
    public void editRole(RoleEditVO vo) {
        // 防越权：禁止修改 SUPER_ADMIN 角色
        if (SUPER_ADMIN_ROLE_ID.equals(vo.getId())) {
            throw new CustomException(ResultCodeEnum.NO_PERMISSION.getCode(), "禁止修改超级管理员角色");
        }

        // 更新角色基本信息
        Role role = new Role();
        role.setId(vo.getId());
        if (vo.getRoleName() != null) role.setRoleName(vo.getRoleName());
        if (vo.getDescription() != null) role.setDescription(vo.getDescription());
        if (vo.getStatus() != null) role.setStatus(vo.getStatus());
        role.setUpdateTime(LocalDateTime.now());
        roleMapper.updateById(role);

        // 处理权限关联
        if (vo.getPermissions() != null) {
            // 先删除旧的权限关联
            LambdaQueryWrapper<RolePermission> deleteWrapper = new LambdaQueryWrapper<>();
            deleteWrapper.eq(RolePermission::getRoleId, vo.getId());
            rolePermissionMapper.delete(deleteWrapper);

            // 插入新的权限关联（格式：module:action）
            for (String perm : vo.getPermissions()) {
                String[] parts = perm.split(":");
                if (parts.length == 2) {
                    RolePermission rp = new RolePermission();
                    rp.setRoleId(vo.getId());
                    rp.setPermissionIdentifier(perm);
                    rolePermissionMapper.insert(rp);
                }
            }
        }

        log.info("编辑角色: id={}, permissions={}", vo.getId(), vo.getPermissions());
    }

    @Override
    public void deleteRole(Long id) {
        // 防越权：禁止删除 SUPER_ADMIN 角色
        if (SUPER_ADMIN_ROLE_ID.equals(id)) {
            throw new CustomException(ResultCodeEnum.NO_PERMISSION.getCode(), "禁止删除超级管理员角色");
        }

        Role role = roleMapper.selectById(id);
        if (role == null) {
            throw new CustomException(ResultCodeEnum.DATA_NOT_EXIST);
        }
        roleMapper.deleteById(id);
        log.info("删除角色: id={}", id);
    }

    @Override
    public PermissionTreeVO getPermissionTree() {
        // 权限模块定义
        Map<String, String> moduleNames = new LinkedHashMap<>();
        moduleNames.put("dashboard", "Dashboard");
        moduleNames.put("user", "User Management");
        moduleNames.put("goods", "Goods Management");
        moduleNames.put("order", "Order Management");
        moduleNames.put("review", "Review Management");
        moduleNames.put("ai", "AI Customer Service");
        moduleNames.put("system", "Permission Management");

        Map<String, List<String>> moduleActions = new LinkedHashMap<>();
        moduleActions.put("dashboard", List.of("view"));
        moduleActions.put("user", List.of("list", "edit", "delete"));
        moduleActions.put("goods", List.of("list", "add", "edit", "delete"));
        moduleActions.put("order", List.of("list", "detail", "accept", "cancel", "status"));
        moduleActions.put("review", List.of("list", "reply", "delete"));
        moduleActions.put("ai", List.of("list", "add", "edit", "delete"));
        moduleActions.put("system", List.of("list", "add", "edit", "delete", "tree"));

        // 查询所有角色的权限并集
        LambdaQueryWrapper<Role> roleWrapper = new LambdaQueryWrapper<>();
        roleWrapper.eq(Role::getDeleted, 0);
        List<Role> roles = roleMapper.selectList(roleWrapper);

        // 收集所有已存在的权限 key（所有角色的并集）
        java.util.Set<String> allPermKeys = new java.util.LinkedHashSet<>();
        for (Role role : roles) {
            LambdaQueryWrapper<RolePermission> rpWrapper = new LambdaQueryWrapper<>();
            rpWrapper.eq(RolePermission::getRoleId, role.getId())
                     .eq(RolePermission::getDeleted, 0);
            List<RolePermission> rolePerms = rolePermissionMapper.selectList(rpWrapper);
            for (RolePermission rp : rolePerms) {
                allPermKeys.add(rp.getPermissionIdentifier());
            }
        }

        // 构建权限树
        List<PermissionModuleVO> modules = new ArrayList<>();
        for (Map.Entry<String, String> entry : moduleNames.entrySet()) {
            PermissionModuleVO moduleVO = new PermissionModuleVO();
            moduleVO.setModule(entry.getKey());
            moduleVO.setModuleName(entry.getValue());

            List<PermissionItemVO> items = new ArrayList<>();
            List<String> actions = moduleActions.getOrDefault(entry.getKey(), new ArrayList<>());
            for (String action : actions) {
                PermissionItemVO itemVO = new PermissionItemVO();
                itemVO.setPermission(action);
                itemVO.setPermissionName(capitalize(action));

                // 所有角色权限并集：只要任一角色有该权限就 checked
                String permKey = entry.getKey() + ":" + action;
                itemVO.setChecked(allPermKeys.contains(permKey));
                items.add(itemVO);
            }
            moduleVO.setPermissions(items);
            modules.add(moduleVO);
        }

        PermissionTreeVO tree = new PermissionTreeVO();
        tree.setModules(modules);
        return tree;
    }

    private String capitalize(String str) {
        if (str == null || str.isEmpty()) return str;
        return str.substring(0, 1).toUpperCase() + str.substring(1);
    }
}
