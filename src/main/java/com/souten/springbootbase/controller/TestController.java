package com.souten.springbootbase.controller;

import com.souten.springbootbase.config.JwtSecurityConfig;
import com.souten.springbootbase.mapper.AdminMapper;
import com.souten.springbootbase.entity.Admin;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.web.bind.annotation.*;
import jakarta.annotation.Resource;
import java.util.*;

/**
 * 临时测试接口 — 用于自动化测试，生产环境应删除
 */
@RestController
@RequestMapping("/api/test")
public class TestController {

    @Resource
    private JwtSecurityConfig jwtSecurityConfig;

    @Resource
    private AdminMapper adminMapper;

    /**
     * 测试用：直接获取管理员 token（绕过验证码）
     */
    @PostMapping("/login")
    public Map<String, Object> testLogin(@RequestParam String username) {
        LambdaQueryWrapper<Admin> query = new LambdaQueryWrapper<>();
        query.eq(Admin::getUsername, username);
        Admin admin = adminMapper.selectOne(query);
        if (admin == null) {
            return Map.of("error", "用户不存在");
        }

        String tokenData = admin.getId() + "-SUPER_ADMIN";
        String token = jwtSecurityConfig.createToken(tokenData);

        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("userId", admin.getId());
        result.put("username", admin.getUsername());
        return result;
    }
}
