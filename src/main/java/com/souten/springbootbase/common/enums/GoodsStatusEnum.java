package com.souten.springbootbase.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 商品状态枚举
 */
@Getter
@AllArgsConstructor
public enum GoodsStatusEnum {
    OFFLINE(0, "已下架"),
    ONLINE(1, "已上架");

    private final Integer code;
    private final String desc;

    public static boolean isValid(Integer status) {
        for (GoodsStatusEnum e : values()) {
            if (e.getCode().equals(status)) {
                return true;
            }
        }
        return false;
    }
}
