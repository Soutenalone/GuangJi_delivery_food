package com.souten.springbootbase.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.souten.springbootbase.entity.RolePermission;
import com.souten.springbootbase.mapper.RolePermissionMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class OrderEditPermissionInitRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(OrderEditPermissionInitRunner.class);

    private final RolePermissionMapper rolePermissionMapper;

    public OrderEditPermissionInitRunner(RolePermissionMapper rolePermissionMapper) {
        this.rolePermissionMapper = rolePermissionMapper;
    }

    @Override
    public void run(String... args) {
        // 为所有角色插入 order:edit 权限（如果不存在）
        Long[] roleIds = {1L, 2L, 3L};
        for (Long roleId : roleIds) {
            LambdaQueryWrapper<RolePermission> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(RolePermission::getRoleId, roleId)
                    .eq(RolePermission::getModule, "order")
                    .eq(RolePermission::getAction, "edit")
                    .eq(RolePermission::getDeleted, 0);
            Long count = rolePermissionMapper.selectCount(wrapper);
            if (count == 0) {
                RolePermission rp = new RolePermission();
                rp.setRoleId(roleId);
                rp.setModule("order");
                rp.setAction("edit");
                rp.setPermissionKey("order:edit");
                rolePermissionMapper.insert(rp);
                log.info("初始化权限: role_id={}, order:edit", roleId);
            }
        }
    }
}
