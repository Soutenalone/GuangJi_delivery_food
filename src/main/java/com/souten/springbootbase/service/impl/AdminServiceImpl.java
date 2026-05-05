package com.souten.springbootbase.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.souten.springbootbase.common.enums.ResultCodeEnum;
import com.souten.springbootbase.common.CustomException;
import com.souten.springbootbase.entity.Admin;
import com.souten.springbootbase.entity.Role;
import com.souten.springbootbase.mapper.AdminMapper;
import com.souten.springbootbase.mapper.RoleMapper;
import com.souten.springbootbase.service.AdminService;
import com.souten.springbootbase.utils.JwtUtil;
import com.souten.springbootbase.vo.response.RoleVO;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;
import java.util.ArrayList;

@Service
public class AdminServiceImpl implements AdminService {

    @Resource
    private AdminMapper adminMapper;

    @Resource
    private RoleMapper roleMapper;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    public Admin login(String username, String password) {
        LambdaQueryWrapper<Admin> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Admin::getUsername, username);
        Admin admin = adminMapper.selectOne(queryWrapper);

        if (admin == null) {
            throw new CustomException(ResultCodeEnum.USER_NOT_EXIST_ERROR);
        }

        if (!passwordEncoder.matches(password, admin.getPassword())) {
            throw new CustomException(ResultCodeEnum.USER_ACCOUNT_ERROR);
        }

        Role role = roleMapper.selectById(admin.getRoleId());
        String roleName = role != null ? role.getRoleKey() : "USER";

        // Generate token: audience=userId-role, sign=admin.password (CLAUDE.md规范)
        String token = JwtUtil.createToken(admin.getId() + "-" + roleName, admin.getPassword());
        admin.setToken(token);

        // Update last login time (avoid optimistic lock issue by using UpdateWrapper)
        LambdaUpdateWrapper<Admin> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(Admin::getId, admin.getId())
                .set(Admin::getLastLoginTime, LocalDateTime.now());
        adminMapper.update(null, updateWrapper);

        return admin;
    }

    @Override
    public List<RoleVO> getRoleList() {
        LambdaQueryWrapper<Role> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Role::getDeleted, 0)
                   .eq(Role::getStatus, 1)
                   .orderByAsc(Role::getId);
        List<Role> roles = roleMapper.selectList(queryWrapper);
        List<RoleVO> voList = new ArrayList<>();
        for (Role role : roles) {
            RoleVO vo = new RoleVO();
            vo.setId(role.getId());
            vo.setRoleName(role.getRoleName());
            vo.setRoleKey(role.getRoleKey());
            vo.setDescription(role.getDescription());
            vo.setStatus(role.getStatus());
            voList.add(vo);
        }
        return voList;
    }

    @Override
    public Admin getById(Integer id) {
        return adminMapper.selectById(id);
    }
}
