package com.souten.springbootbase.controller;

import com.souten.springbootbase.common.Result;
import com.souten.springbootbase.common.enums.ResultCodeEnum;
import com.souten.springbootbase.service.UserService;
import com.souten.springbootbase.util.EmailCodeSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.Map;

@RestController
@RequestMapping("/api/email")
public class EmailCodeController {

    private static final Logger log = LoggerFactory.getLogger(EmailCodeController.class);

    @Resource
    private EmailCodeSender emailCodeSender;

    @Resource
    private UserService userService;

    @PostMapping("/send-code")
    public Result<Void> sendCode(@RequestBody Map<String, String> body) {
        String email = body.get("email");
        if (email == null || email.trim().isEmpty()) {
            return Result.error(ResultCodeEnum.PARAM_ERROR);
        }
        boolean success = emailCodeSender.sendCode(email.trim());
        if (success) {
            return Result.success();
        } else {
            return Result.error(ResultCodeEnum.SYSTEM_ERROR);
        }
    }

    @PostMapping("/verify-code")
    public Result<Void> verifyCode(@RequestBody Map<String, String> body) {
        String email = body.get("email");
        String code = body.get("code");
        if (email == null || email.trim().isEmpty() || code == null || code.trim().isEmpty()) {
            return Result.error(ResultCodeEnum.PARAM_ERROR);
        }
        boolean success = emailCodeSender.verifyCode(email.trim(), code.trim());
        if (success) {
            return Result.success();
        } else {
            return Result.error(ResultCodeEnum.EMAIL_CODE_ERROR);
        }
    }

    @PostMapping("/reset-password")
    public Result<Void> resetPassword(@RequestBody Map<String, String> body) {
        String email = body.get("email");
        String code = body.get("emailCode");
        String newPassword = body.get("newPassword");
        if (email == null || email.trim().isEmpty() || code == null || code.trim().isEmpty() || newPassword == null || newPassword.trim().isEmpty()) {
            return Result.error(ResultCodeEnum.PARAM_ERROR);
        }
        userService.resetPassword(email.trim(), code.trim(), newPassword.trim());
        return Result.success();
    }
}
