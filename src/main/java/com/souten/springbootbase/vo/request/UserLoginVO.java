package com.souten.springbootbase.vo.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UserLoginVO {

    @NotBlank(message = "邮箱不能为空")
    private String email;

    @NotBlank(message = "密码不能为空")
    private String password;
}