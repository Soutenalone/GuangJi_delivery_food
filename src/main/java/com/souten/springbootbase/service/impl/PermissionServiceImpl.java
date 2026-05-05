package com.souten.springbootbase.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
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
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 权限 Service 实现
 * 优化：添加逻辑删除过滤，添加日志
 */
@Service
public class PermissionServiceImpl implements PermissionService {

    private static final Logger log = LoggerFactory.getLogger(PermissionServiceImpl.class);

    @Resource
    private RoleMapper roleMapper;

    @Resource
    private RolePermissionMapper rolePermissionMapper;

    @Override
    public List<RoleVO> getRoleList() {
        LambdaQueryWrapper<Role> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Role::getDeleted, 0);
        queryWrapper.orderByAsc(Role::getId);
        List<Role> roles = roleMapper.selectList(queryWrapper);
        List<RoleVO> voList = new ArrayList<>();
        for (Role role : roles) {
            RoleVO vo = new RoleVO();
            BeanUtils.copyProperties(role, vo);
            // 查询角色权限
            LambdaQueryWrapper<RolePermission> rpWrapper = new LambdaQueryWrapper<>();
            rpWrapper.eq(RolePermission::getRoleId, role.getId());
            List<RolePermission> rolePerms = rolePermissionMapper.selectList(rpWrapper);
            List<String> permStrings = rolePerms.stream()
                    .map(rp -> rp.getModule() + "-" + rp.getPermission())
                    .collect(java.util.stream.Collectors.toList());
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
        LambdaUpdateWrapper<Role> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Role::getId, vo.getId());
        updateWrapper.eq(Role::getDeleted, 0);
        updateWrapper.set(Role::getUpdateTime, LocalDateTime.now());

        if (vo.getRoleName() != null) {
            updateWrapper.set(Role::getRoleName, vo.getRoleName());
        }
        if (vo.getDescription() != null) {
            updateWrapper.set(Role::getDescription, vo.getDescription());
        }
        if (vo.getStatus() != null) {
            updateWrapper.set(Role::getStatus, vo.getStatus());
        }

        roleMapper.update(null, updateWrapper);

        // 处理权限关联
        if (vo.getPermissions() != null) {
            // 先删除旧的权限关联
            LambdaQueryWrapper<RolePermission> deleteWrapper = new LambdaQueryWrapper<>();
            deleteWrapper.eq(RolePermission::getRoleId, vo.getId());
            rolePermissionMapper.delete(deleteWrapper);

            // 插入新的权限关联
            for (String perm : vo.getPermissions()) {
                String[] parts = perm.split("-");
                if (parts.length >= 2) {
                    RolePermission rp = new RolePermission();
                    rp.setRoleId(vo.getId());
                    rp.setModule(parts[0]);
                    rp.setPermission(parts[1]);
                    rolePermissionMapper.insert(rp);
                }
            }
        }

        log.info("编辑角色: id={}", vo.getId());
    }

    @Override
    public void deleteRole(Long id) {
        Role role = roleMapper.selectById(id);
        if (role == null || role.getDeleted() == 1) {
            throw new com.souten.springbootbase.common.CustomException(
                    com.souten.springbootbase.common.enums.ResultCodeEnum.DATA_NOT_EXIST);
        }
        roleMapper.deleteById(id);
        log.info("删除角色: id={}", id);
    }

    @Override
    public PermissionTreeVO getPermissionTree() {
        Map<String, String> moduleNames = new LinkedHashMap<>();
        moduleNames.put("dashboard", "Dashboard");
        moduleNames.put("user", "User Management");
        moduleNames.put("goods", "Goods Management");
        moduleNames.put("orders", "Order Management");
        moduleNames.put("review", "Review Management");
        moduleNames.put("permission", "Permission Management");

        Map<String, List<String>> modulePermissions = new LinkedHashMap<>();
        modulePermissions.put("dashboard", List.of("view"));
        modulePermissions.put("user", List.of("list", "edit", "delete"));
        modulePermissions.put("goods", List.of("list", "add", "edit", "delete"));
        modulePermissions.put("orders", List.of("list", "detail", "accept", "cancel", "status"));
        modulePermissions.put("review", List.of("list", "reply", "delete"));
        modulePermissions.put("permission", List.of("list", "add", "edit", "delete", "tree"));

        LambdaQueryWrapper<Role> roleWrapper = new LambdaQueryWrapper<>();
        roleWrapper.eq(Role::getDeleted, 0);
        List<Role> roles = roleMapper.selectList(roleWrapper);
        Map<Long, List<RolePermission>> rolePermMap = new LinkedHashMap<>();
        for (Role role : roles) {
            LambdaQueryWrapper<RolePermission> rpWrapper = new LambdaQueryWrapper<>();
            rpWrapper.eq(RolePermission::getRoleId, role.getId());
            List<RolePermission> rolePerms = rolePermissionMapper.selectList(rpWrapper);
            rolePermMap.put(role.getId(), rolePerms);
        }

        List<PermissionModuleVO> modules = new ArrayList<>();
        for (Map.Entry<String, String> entry : moduleNames.entrySet()) {
            PermissionModuleVO moduleVO = new PermissionModuleVO();
            moduleVO.setModule(entry.getKey());
            moduleVO.setModuleName(entry.getValue());

            List<PermissionItemVO> items = new ArrayList<>();
            List<String> perms = modulePermissions.getOrDefault(entry.getKey(), new ArrayList<>());
            for (String perm : perms) {
                PermissionItemVO itemVO = new PermissionItemVO();
                itemVO.setPermission(perm);
                itemVO.setPermissionName(perm.substring(0, 1).toUpperCase() + perm.substring(1));

                boolean checked = false;
                for (List<RolePermission> rolePerms : rolePermMap.values()) {
                    for (RolePermission rp : rolePerms) {
                        if (rp.getModule().equals(entry.getKey()) && rp.getPermission().equals(perm)) {
                            checked = true;
                            break;
                        }
                    }
                    if (checked) break;
                }
                itemVO.setChecked(checked);
                items.add(itemVO);
            }
            moduleVO.setPermissions(items);
            modules.add(moduleVO);
        }

        PermissionTreeVO tree = new PermissionTreeVO();
        tree.setModules(modules);
        return tree;
    }
}
