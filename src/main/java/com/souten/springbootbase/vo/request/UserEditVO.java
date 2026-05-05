package com.souten.springbootbase.vo.request;

import lombok.Data;

import jakarta.validation.constraints.NotNull;

@Data
public class UserEditVO {

    @NotNull
    private Long id;

    private String nickname;

    private String email;

    private String phone;

    private String memberLevel;
}
