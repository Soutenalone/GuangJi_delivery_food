package com.souten.springbootbase.vo.request;

import lombok.Data;

import jakarta.validation.constraints.NotNull;

@Data
public class OrderStatusUpdateVO {

    @NotNull(message = "状态不能为空")
    private Integer status;
}
