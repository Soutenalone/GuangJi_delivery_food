package com.souten.springbootbase.config;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.souten.springbootbase.common.Constants;
import com.souten.springbootbase.common.security.CustomUserDetails;
import com.souten.springbootbase.entity.Admin;
import com.souten.springbootbase.entity.RolePermission;
import com.souten.springbootbase.entity.User;
import com.souten.springbootbase.mapper.AdminMapper;
import com.souten.springbootbase.mapper.RolePermissionMapper;
import com.souten.springbootbase.mapper.UserMapper;
import io.jsonwebtoken.Claims;
import jakarta.annotation.Resource;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Spring Security JWT 认证过滤器
 * 使用统一的独立签名密钥（JwtSecurityConfig），而非用户密码
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    @Resource
    private JwtSecurityConfig jwtSecurityConfig;

    @Resource
    private AdminMapper adminMapper;

    @Resource
    private UserMapper userMapper;

    @Resource
    private RolePermissionMapper rolePermissionMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String requestUri = request.getRequestURI();
        log.info("[JwtFilter] >>> 进入过滤器 URI={} method={}", requestUri, request.getMethod());

        // 对于公开接口，即使token无效也继续执行（与 SecurityConfig 保持一致）
        boolean isPublicPath = requestUri.startsWith("/api/email/") ||
                              requestUri.startsWith("/api/unified/") ||
                              requestUri.startsWith("/api/user/public/") ||
                              requestUri.startsWith("/api/user/register") ||
                              requestUri.startsWith("/api/user/login") ||
                              requestUri.startsWith("/api/admin/login") ||
                              requestUri.startsWith("/api/admin/register") ||
                              requestUri.startsWith("/api/admin/captcha") ||
                              requestUri.startsWith("/api/admin/roles/public") ||
                              requestUri.startsWith("/api/goods/") ||
                              requestUri.startsWith("/api/category/") ||
                              requestUri.startsWith("/api/banner/") ||
                              requestUri.startsWith("/api/ai/faq") ||
                              requestUri.startsWith("/api/ai/knowledge") ||
                              requestUri.startsWith("/api/ai/chat/") ||
                              requestUri.startsWith("/api/notifications/sse/") ||
                              requestUri.startsWith("/swagger-ui") ||
                              requestUri.startsWith("/v3/api-docs") ||
                              requestUri.startsWith("/uploads/");

        log.info("[JwtFilter] isPublicPath={}", isPublicPath);

        String token = request.getHeader(Constants.TOKEN);

        if (ObjectUtil.isEmpty(token)) {
            token = request.getParameter(Constants.TOKEN);
        }

        log.info("[JwtFilter] token={}", StringUtils.hasText(token) ? "存在(长度=" + token.length() + ")" : "为空");

        if (!StringUtils.hasText(token)) {
            log.info("[JwtFilter] token为空，直接放行");
            filterChain.doFilter(request, response);
            return;
        }

        if (SecurityContextHolder.getContext().getAuthentication() != null) {
            log.info("[JwtFilter] SecurityContext已有认证，直接放行");
            filterChain.doFilter(request, response);
            return;
        }

        try {
            log.info("[JwtFilter] 开始解析token...");
            Claims claims = jwtSecurityConfig.parseToken(token);
            String audience = claims.getAudience();
            log.info("[JwtFilter] token解析成功: audience={}", audience);

            if (!StringUtils.hasText(audience)) {
                log.warn("[JwtFilter] audience为空");
                handleTokenError(isPublicPath, request, response, filterChain);
                return;
            }

            int firstDash = audience.indexOf('-');
            if (firstDash < 0) {
                log.warn("[JwtFilter] audience格式错误，无dash: {}", audience);
                handleTokenError(isPublicPath, request, response, filterChain);
                return;
            }
            Long userId = Long.valueOf(audience.substring(0, firstDash));

            int secondDash = audience.indexOf('-', firstDash + 1);
            String role = (secondDash >= 0)
                    ? audience.substring(firstDash + 1, secondDash)
                    : audience.substring(firstDash + 1);

            log.info("[JwtFilter] 解析结果: userId={} role={}", userId, role);

            boolean isAdmin = role.contains("ADMIN") || role.contains("SUPER_ADMIN")
                    || role.contains("ORDER_ADMIN") || role.contains("GOODS_ADMIN");

            if (isAdmin) {
                Admin admin = adminMapper.selectById(userId);
                if (admin == null) {
                    log.warn("[JwtFilter] admin不存在: userId={}", userId);
                    handleTokenError(isPublicPath, request, response, filterChain);
                    return;
                }
            } else {
                User user = userMapper.selectById(userId);
                if (user == null) {
                    log.warn("[JwtFilter] user不存在: userId={}", userId);
                    handleTokenError(isPublicPath, request, response, filterChain);
                    return;
                }
            }

            List<String> permissions = new ArrayList<>();
            if (isAdmin) {
                Admin admin = adminMapper.selectById(userId);
                if (admin != null && admin.getRoleId() != null) {
                    LambdaQueryWrapper<RolePermission> rpWrapper = new LambdaQueryWrapper<>();
                    rpWrapper.eq(RolePermission::getRoleId, admin.getRoleId().longValue())
                             .eq(RolePermission::getDeleted, 0);
                    List<RolePermission> rpList = rolePermissionMapper.selectList(rpWrapper);
                    for (RolePermission rp : rpList) {
                        permissions.add(rp.getPermissionIdentifier());
                    }
                }
            }

            CustomUserDetails userDetails = new CustomUserDetails(userId, role, permissions);
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            request.setAttribute("userId", userId);
            log.info("[JwtFilter] 认证成功，SecurityContext已设置 userId={}", userId);
        } catch (Exception e) {
            log.error("[JwtFilter] token验证异常: {} - {}", e.getClass().getName(), e.getMessage());
            handleTokenError(isPublicPath, request, response, filterChain);
            return;
        }

        log.info("[JwtFilter] 调用 filterChain.doFilter 继续处理");
        filterChain.doFilter(request, response);
    }
    
    private void handleTokenError(boolean isPublicPath, HttpServletRequest request, 
                                 HttpServletResponse response, FilterChain filterChain) 
                                 throws ServletException, IOException {
        if (isPublicPath) {
            filterChain.doFilter(request, response);
        } else {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":\"401\",\"msg\":\"Token无效或已过期\"}");
        }
    }
}
