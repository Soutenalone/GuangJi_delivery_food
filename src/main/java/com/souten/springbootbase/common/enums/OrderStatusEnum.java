package com.souten.springbootbase.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 订单状态枚举
 */
@Getter
@AllArgsConstructor
public enum OrderStatusEnum {
    PENDING("PENDING", "待付款"),
    MAKING("MAKING", "制作中"),
    DELIVERING("DELIVERING", "配送中"),
    COMPLETED("COMPLETED", "已完成"),
    CANCELLED("CANCELLED", "已取消");

    private final String code;
    private final String desc;

    public static boolean isValid(String status) {
        for (OrderStatusEnum e : values()) {
            if (e.getCode().equals(status)) {
                return true;
            }
        }
        return false;
    }

    public static String getDesc(String status) {
        for (OrderStatusEnum e : values()) {
            if (e.getCode().equals(status)) {
                return e.getDesc();
            }
        }
        return status;
    }
}
