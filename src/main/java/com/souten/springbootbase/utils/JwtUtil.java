package com.souten.springbootbase.utils;

import com.souten.springbootbase.common.Constants;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Base64;

@Component
public class JwtUtil {

    // 获取安全密钥（自动校验32字节，不满足直接抛异常）
    private SecretKey getSecretKey() {
        byte[] decoded = Base64.getDecoder().decode(Constants.JWT_SECRET_BASE64);
        return Keys.hmacShaKeyFor(decoded);
    }

    /**
     *
     * 登录成功后生成 token
     */
    public String createToken(Integer userId, String role) {
        String userRole = userId + "-" + role;
        SecretKey key = getSecretKey();

        return Jwts.builder()
                .setAudience(userRole)
                // .setExpiration(new Date(System.currentTimeMillis() + 7*24*60*60*1000)) // 如需过期打开
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * 解析 token 获取 Claims
     */
    public Claims parseToken(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSecretKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
}