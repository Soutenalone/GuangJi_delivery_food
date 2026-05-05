package com.souten.springbootbase.vo.request;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;

@Data
public class AdminLoginVO {
    @NotBlank(message = "账号不能为空")
    private String username;

    @NotBlank(message = "密码不能为空")
    private String password;

    @NotBlank(message = "验证码不能为空")
    private String captcha;

    @NotBlank(message = "角色不能为空")
    private String role;
}
