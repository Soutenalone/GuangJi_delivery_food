package com.souten.springbootbase.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 统一响应码枚举
 */
@Getter
@AllArgsConstructor
public enum ResultCodeEnum {
    SUCCESS(200, "操作成功"),

    PARAM_ERROR(400, "参数错误"),
    NO_LOGIN(401, "未登录"),
    NO_PERMISSION(403, "无权限"),
    DATA_NOT_EXIST(501, "数据不存在"),
    REPEAT_SUBMIT(502, "请勿重复提交"),
    VERSION_ERROR(503, "数据已更新，请刷新重试"),

    TOKEN_INVALID_ERROR(401, "无效的token"),
    TOKEN_CHECK_ERROR(401, "token验证失败，请重新登录"),

    SYSTEM_ERROR(500, "系统异常"),
    USER_EXIST_ERROR(5001, "用户名已存在"),
    USER_NOT_LOGIN(5002, "用户未登录"),
    USER_ACCOUNT_ERROR(5003, "账号或密码错误"),
    USER_NOT_EXIST_ERROR(5004, "用户不存在");

    private final Integer code;
    private final String desc;
}
