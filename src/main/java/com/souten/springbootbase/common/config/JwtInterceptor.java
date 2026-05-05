package com.souten.springbootbase.common.config;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import com.souten.springbootbase.common.Constants;
import com.souten.springbootbase.common.CustomException;
import com.souten.springbootbase.common.enums.ResultCodeEnum;
import com.souten.springbootbase.entity.Admin;
import com.souten.springbootbase.entity.User;
import com.souten.springbootbase.mapper.AdminMapper;
import com.souten.springbootbase.mapper.UserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import javax.crypto.SecretKey;
import java.util.Base64;

/**
 * JWT 全局拦截器 — 使用 jjwt (io.jsonwebtoken) 验证
 */
@Component
public class JwtInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(JwtInterceptor.class);

    @Resource
    private AdminMapper adminMapper;

    @Resource
    private UserMapper userMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String token = request.getHeader(Constants.TOKEN);
        if (ObjectUtil.isEmpty(token)) {
            token = request.getParameter(Constants.TOKEN);
        }
        if (ObjectUtil.isEmpty(token)) {
            throw new CustomException(ResultCodeEnum.TOKEN_INVALID_ERROR);
        }

        try {
            // 解析 token payload（Base64 解码第二部分获取 audience）
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                throw new CustomException(ResultCodeEnum.TOKEN_INVALID_ERROR);
            }
            String payload = new String(Base64.getUrlDecoder().decode(parts[1]));
            String audience = extractAudience(payload);
            if (StrUtil.isEmpty(audience)) {
                throw new CustomException(ResultCodeEnum.TOKEN_INVALID_ERROR);
            }
            String[] split = audience.split("-");
            if (split.length < 2) {
                throw new CustomException(ResultCodeEnum.TOKEN_INVALID_ERROR);
            }
            Integer userId = Integer.valueOf(split[0]);
            String role = split[1];

            // 根据角色获取 password 验证签名
            String password;
            if (role.contains("ADMIN") || role.contains("SUPER_ADMIN") || role.contains("ORDER_ADMIN") || role.contains("GOODS_ADMIN")) {
                Admin admin = adminMapper.selectById(userId);
                if (admin == null) {
                    throw new CustomException(ResultCodeEnum.USER_NOT_EXIST_ERROR);
                }
                password = admin.getPassword();
            } else {
                User user = userMapper.selectById(userId.longValue());
                if (user == null) {
                    throw new CustomException(ResultCodeEnum.USER_NOT_EXIST_ERROR);
                }
                password = user.getPassword();
            }

            // 用 password 验证 token 签名
            SecretKey key = Keys.hmacShaKeyFor(password.getBytes());
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(key)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();

            request.setAttribute("userId", userId);
            request.setAttribute("role", role);

        } catch (CustomException e) {
            throw e;
        } catch (Exception e) {
            log.error("Token 验证失败", e);
            throw new CustomException(ResultCodeEnum.TOKEN_INVALID_ERROR);
        }

        return true;
    }

    private String extractAudience(String payload) {
        String search = "\"aud\":\"";
        int start = payload.indexOf(search);
        if (start < 0) return null;
        start += search.length();
        int end = payload.indexOf("\"", start);
        if (end < 0) return null;
        return payload.substring(start, end);
    }
}
