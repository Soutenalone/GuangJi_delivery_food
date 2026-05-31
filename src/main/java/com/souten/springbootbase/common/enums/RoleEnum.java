package com.souten.springbootbase.common.enums;

/**
 * 角色枚举 — BEAC 权限体系
 */
public enum RoleEnum {
    // 超级管理员
    SUPER_ADMIN("SUPER_ADMIN", "超级管理员"),
    // 普通管理员
    ADMIN("ADMIN", "普通管理员"),
    // 订单管理员
    ORDER_ADMIN("ORDER_ADMIN", "订单管理员"),
    // 商品管理员
    GOODS_ADMIN("GOODS_ADMIN", "商品管理员"),
    // 访客管理员（具有除角色权限修改外的所有权限）
    GUEST_ADMIN("GUEST_ADMIN", "访客管理员"),
    // 普通用户
    USER("USER", "普通用户");

    private final String code;
    private final String desc;

    RoleEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }
}
