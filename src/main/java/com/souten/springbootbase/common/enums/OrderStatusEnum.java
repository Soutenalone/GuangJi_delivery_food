package com.souten.springbootbase.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 订单状态枚举
 * 数据库 order.status 使用 tinyint 存储：10=待付款 20=制作中 30=配送中 40=已完成 50=已取消
 */
@Getter
@AllArgsConstructor
public enum OrderStatusEnum {
    PENDING(10, "待付款"),
    MAKING(20, "制作中"),
    DELIVERING(30, "配送中"),
    COMPLETED(40, "已完成"),
    CANCELLED(50, "已取消");

    private final Integer code;
    private final String desc;

    public static boolean isValid(Integer status) {
        for (OrderStatusEnum e : values()) {
            if (e.getCode().equals(status)) {
                return true;
            }
        }
        return false;
    }

    public static String getDesc(Integer status) {
        if (status == null) return "未知状态";
        for (OrderStatusEnum e : values()) {
            if (e.getCode().equals(status)) {
                return e.getDesc();
            }
        }
        return "未知状态";
    }

    /**
     * 根据状态码返回枚举名称（用于前端状态判断）
     * 如: 10 -> "PENDING", 20 -> "MAKING"
     * 找不到匹配时返回 "UNKNOWN" 而非原始数字字符串
     */
    public static String nameOf(Integer status) {
        if (status == null) return "UNKNOWN";
        for (OrderStatusEnum e : values()) {
            if (e.getCode().equals(status)) {
                return e.name();
            }
        }
        return "UNKNOWN";
    }
}
