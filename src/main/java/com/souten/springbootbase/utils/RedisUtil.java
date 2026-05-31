package com.souten.springbootbase.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import lombok.RequiredArgsConstructor;

import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
public class RedisUtil {

    private final RedisTemplate<String, Object> redisTemplate;
    
    /**
     * 设置值（毫秒）
     */
    public void set(String key, Object value, long time) {
        try {
            redisTemplate.opsForValue().set(key, value, time, TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            // Redis 未启用时忽略
        }
    }

    /**
     * 设置值（带时间单位）
     */
    public boolean set(String key, Object value, long time, TimeUnit unit) {
        try {
            if (value == null) {
                redisTemplate.opsForValue().set(key, null, 60, TimeUnit.SECONDS);
            } else {
                redisTemplate.opsForValue().set(key, value, time, unit);
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 获取值
     */
    public Object get(String key) {
        try {
            return redisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 获取值并转换为指定类型（通过 JSON 序列化转换）
     */
    @SuppressWarnings("unchecked")
    public <T> T get(String key, Class<T> clazz) {
        try {
            Object value = redisTemplate.opsForValue().get(key);
            if (value == null) {
                return null;
            }
            // 如果已经是目标类型，直接强转
            if (clazz.isInstance(value)) {
                return (T) value;
            }
            // 否则通过 JSON 转换
            ObjectMapper mapper = new ObjectMapper();
            return mapper.convertValue(value, clazz);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 删除键
     */
    public boolean delete(String key) {
        try {
            redisTemplate.delete(key);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 判断键是否存在
     */
    public boolean hasKey(String key) {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(key));
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 设置过期时间
     */
    public boolean expire(String key, long time, TimeUnit unit) {
        try {
            return Boolean.TRUE.equals(redisTemplate.expire(key, time, unit));
        } catch (Exception e) {
            return false;
        }
    }
}
