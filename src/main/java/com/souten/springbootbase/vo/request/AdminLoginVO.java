package com.souten.springbootbase.vo.request;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;

@Data
public class AdminLoginVO {
    @NotBlank(message = "账号不能为空")
    private String username;

    @NotBlank(message = "密码不能为空")
    private String password;

    private String captcha;

    private String captchaId;

    private String role;
}
