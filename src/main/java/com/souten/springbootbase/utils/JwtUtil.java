package com.souten.springbootbase.utils;

import cn.hutool.core.date.DateUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.List;

/**
 * Token 工具类
 * 统一使用 password 作为签名密钥（CLAUDE.md 规范）
 */
@Component
public class JwtUtil {

    /**
     * 生成 token
     * @param data audience 数据（格式：userId-role）
     * @param sign 签名密钥（用户密码）
     */
    public static String createToken(String data, String sign) {
        SecretKey key = Keys.hmacShaKeyFor(sign.getBytes());
        return Jwts.builder()
                .setAudience(data)
                .setExpiration(DateUtil.offsetHour(new Date(), 26280))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * 生成携带权限列表的 token
     * @param userId 用户ID
     * @param roleKey 角色标识
     * @param permissions 权限列表（格式：module:action）
     * @param sign 签名密钥（用户密码）
     * @return JWT token
     */
    public static String createTokenWithPermissions(String userId, String roleKey,
            List<String> permissions, String sign) {
        String permStr = permissions != null && !permissions.isEmpty()
                ? String.join(",", permissions) : "";
        String data = userId + "-" + roleKey + "-" + permStr;
        return createToken(data, sign);
    }

    /**
     * 验证并解析 token
     * @param token JWT token
     * @param sign 签名密钥（用户密码）
     */
    public static Claims parseToken(String token, String sign) {
        SecretKey key = Keys.hmacShaKeyFor(sign.getBytes());
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
}
