package com.souten.springbootbase.utils;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import lombok.RequiredArgsConstructor;

import java.util.concurrent.TimeUnit;

// @Component  // 暂时禁用，需要配置 Redis 后才能使用
@RequiredArgsConstructor
public class RedisUtil {

    private final RedisTemplate<String, Object> redisTemplate;
    
    /**
     * 设置值
     */
    public void set(String key, Object value, long time) {
        try {
            redisTemplate.opsForValue().set(key, value, time, TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            // Redis 未启用时忽略
        }
    }

    // 空值缓存时间（防止穿透）
    private static final long NULL_VALUE_EXPIRE = 60;

    // ====================== 查询 ======================
    public Object get(String key) {
        try {
            return redisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            return null;
        }
    }

    // ====================== 写入（支持空值） ======================
    public boolean set(String key, Object value, long time, TimeUnit unit) {
        try {
            // 空值也缓存，防穿透
            if (value == null) {
                redisTemplate.opsForValue().set(key, null, NULL_VALUE_EXPIRE, TimeUnit.SECONDS);
            } else {
                redisTemplate.opsForValue().set(key, value, time, unit);
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ====================== 删除 ======================
    public boolean delete(String key) {
        try {
            redisTemplate.delete(key);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
