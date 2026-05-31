package com.souten.springbootbase.util;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.serializer.StringRedisSerializer;

public class RedisRead {
    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Usage: RedisRead <key>");
            return;
        }
        RedisConnectionFactory factory = new LettuceConnectionFactory("139.129.50.59", 6379);
        ((LettuceConnectionFactory) factory).afterPropertiesSet();
        StringRedisTemplate template = new StringRedisTemplate(factory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new StringRedisSerializer());
        template.afterPropertiesSet();
        String val = template.opsForValue().get(args[0]);
        System.out.println("Value: " + val);
    }
}
