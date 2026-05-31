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
    GOODS_OFFLINE(504, "商品已下架"),
    GOODS_STOCK_INSUFFICIENT(505, "商品库存不足"),
    REPEAT_SUBMIT(502, "请勿重复提交"),
    VERSION_ERROR(503, "数据已更新，请刷新重试"),

    TOKEN_INVALID_ERROR(401, "无效的token"),
    TOKEN_CHECK_ERROR(401, "token验证失败，请重新登录"),

    SYSTEM_ERROR(500, "系统异常"),
    USER_EXIST_ERROR(5001, "用户名已存在"),
    USER_NOT_LOGIN(5002, "用户未登录"),
    USER_ACCOUNT_ERROR(5003, "账号或密码错误"),
    USER_NOT_EXIST_ERROR(5004, "用户不存在"),
    CAPTCHA_ERROR(5005, "验证码错误或已过期"),
    EMAIL_CODE_ERROR(508, "邮箱验证码错误或已过期"),
    WALLET_BALANCE_INSUFFICIENT(506, "钱包余额不足"),
    ORDER_CANNOT_PAY(507, "订单当前状态不可支付"),
    RATE_LIMIT_EXCEEDED(429, "请求过于频繁，请稍后再试"),
    XSS_ATTACK_DETECTED(400, "请求包含非法字符");

    private final Integer code;
    private final String desc;
}
