package com.souten.springbootbase.controller;

import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.entity.Admin;
import com.souten.springbootbase.service.AdminService;
import com.souten.springbootbase.vo.request.AdminLoginVO;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    @Resource
    private AdminService adminService;

    @PostMapping("/login")
    public Result login(@Valid @RequestBody AdminLoginVO vo) {
        Admin admin = adminService.login(vo.getUsername(), vo.getPassword());

        // Update last login time
        admin.setLastLoginTime(java.time.LocalDateTime.now());

        Map<String, Object> data = new HashMap<>();
        data.put("token", admin.getToken());
        return Result.success(data);
    }

    @GetMapping("/captcha")
    public Result captcha() {
        Map<String, String> data = new HashMap<>();
        data.put("captchaId", "mock");
        data.put("captchaImg", "base64...");
        return Result.success(data);
    }

    @GetMapping("/roles")
    public Result roles() {
        return Result.success(adminService.getRoleList());
    }
}
