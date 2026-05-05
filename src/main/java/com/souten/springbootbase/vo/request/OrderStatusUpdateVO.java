package com.souten.springbootbase.vo.request;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;

@Data
public class OrderStatusUpdateVO {

    @NotBlank
    private String status;
}
