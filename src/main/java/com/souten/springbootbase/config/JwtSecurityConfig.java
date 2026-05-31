package com.souten.springbootbase.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtSecurityConfig {

    @Value("${jwt.secret-key:DEFAULT_SECRET_KEY_MUST_BE_CHANGED_IN_PRODUCTION_32_BYTES_MIN}")
    private String secretKey;

    @Value("${jwt.expiration-hours:26280}")
    private long expirationHours;

    public SecretKey getSigningKey() {
        byte[] keyBytes = secretKey.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalStateException("JWT 签名密钥长度至少 32 字节");
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String createToken(String data) {
        return Jwts.builder()
                .setAudience(data)
                .setExpiration(new Date(System.currentTimeMillis() + expirationHours * 3600 * 1000))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    public Claims parseToken(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    public long getExpirationHours() {
        return expirationHours;
    }
}
