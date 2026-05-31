package com.souten.springbootbase.utils;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

public final class UserContext {

    private UserContext() {}

    public static Long getUserId() {
        Object val = getRequest().getAttribute("userId");
        if (val == null) return null;
        if (val instanceof Long) return (Long) val;
        if (val instanceof Integer) return ((Integer) val).longValue();
        return Long.valueOf(val.toString());
    }

    public static String getRole() {
        return (String) getRequest().getAttribute("role");
    }

    // 底层统一获取request
    private static HttpServletRequest getRequest() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            throw new RuntimeException("非Web请求环境，无法获取用户信息");
        }
        return attrs.getRequest();
    }
}