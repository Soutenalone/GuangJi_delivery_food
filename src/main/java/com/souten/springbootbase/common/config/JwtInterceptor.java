package com.souten.springbootbase.common.config;

import cn.hutool.core.util.ObjectUtil;
import com.souten.springbootbase.common.Constants;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * JWT 拦截器 — 负责公开路径白名单放行 + 从 SecurityContext 注入 userId/role
 * JWT 验证已由 JwtAuthenticationFilter（Spring Security 过滤器）统一处理，此处不再重复验证
 */
@Component
public class JwtInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(JwtInterceptor.class);

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String path = request.getRequestURI();
        String method = request.getMethod();
        log.info("[JwtInterceptor] URI={} method={}", path, method);

        if ("OPTIONS".equalsIgnoreCase(method)) {
            return true;
        }

        // 公开路径无需认证（与 JwtAuthenticationFilter / SecurityConfig 保持一致）
        if (path.startsWith("/api/ai/chat/") ||
            path.startsWith("/api/admin/login") ||
            path.startsWith("/api/admin/register") ||
            path.startsWith("/api/admin/captcha") ||
            path.startsWith("/api/admin/roles/public") ||
            path.startsWith("/api/user/login") ||
            path.startsWith("/api/user/register") ||
            path.startsWith("/api/user/public/") ||
            path.startsWith("/api/unified/") ||
            path.startsWith("/api/email/") ||
            path.startsWith("/api/goods/") ||
            path.startsWith("/api/category/") ||
            path.startsWith("/api/banner/") ||
            path.startsWith("/api/ai/faq") ||
            path.startsWith("/api/ai/knowledge") ||
            path.startsWith("/api/notifications/sse/") ||
            path.startsWith("/swagger-ui") ||
            path.startsWith("/v3/api-docs") ||
            path.startsWith("/uploads/")) {
            return true;
        }

        // 从 SecurityContext 取认证信息（由 JwtAuthenticationFilter 设置）
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof com.souten.springbootbase.common.security.CustomUserDetails userDetails) {
            request.setAttribute("userId", userDetails.getUserId());
            request.setAttribute("role", userDetails.getRoleKey());
            return true;
        }

        // 无认证信息，放行（后续控制器或 @PreAuthorize 会处理权限校验）
        return true;
    }
}
