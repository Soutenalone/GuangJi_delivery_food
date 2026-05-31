package com.souten.springbootbase.controller;

import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.service.AdminService;
import com.souten.springbootbase.service.CaptchaService;
import com.souten.springbootbase.vo.request.UnifiedLoginVO;
import com.souten.springbootbase.vo.request.UnifiedRegisterVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import java.util.Map;

@RestController
@RequestMapping("/api/unified")
public class UnifiedAuthController {

    private static final Logger log = LoggerFactory.getLogger(UnifiedAuthController.class);

    @Resource
    private AdminService adminService;

    @Resource
    private CaptchaService captchaService;

    /**
     * 获取验证码（无需鉴权）
     */
    @GetMapping("/captcha")
    public Result captcha() {
        return Result.success(captchaService.generateCaptcha());
    }

    @PostMapping("/register")
    public Result<Map<String, Object>> register(@Valid @RequestBody UnifiedRegisterVO vo) {
        log.info("统一注册请求: email={}", vo.getEmail());
        Map<String, Object> result = adminService.unifiedRegister(vo);
        return Result.success(result);
    }

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@Valid @RequestBody UnifiedLoginVO vo) {
        log.info("统一登录请求: email={}", vo.getEmail());
        Map<String, Object> result = adminService.unifiedLogin(vo);
        return Result.success(result);
    }
}
