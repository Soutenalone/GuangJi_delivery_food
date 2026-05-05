package com.souten.springbootbase.vo.request;

import lombok.Data;

import jakarta.validation.constraints.NotNull;

@Data
public class UserStatusUpdateVO {

    @NotNull
    private Integer status;
}
