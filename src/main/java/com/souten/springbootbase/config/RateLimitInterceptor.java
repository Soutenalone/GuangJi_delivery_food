package com.souten.springbootbase.config;

import com.souten.springbootbase.common.enums.ResultCodeEnum;
import com.souten.springbootbase.common.CustomException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Component
@Slf4j
public class RateLimitInterceptor implements HandlerInterceptor {
    private final Optional<StringRedisTemplate> stringRedisTemplateOpt;

    private static final Map<String, RateLimitRule> RATE_LIMIT_RULES = new HashMap<>();

    @Data
    static class RateLimitRule {
        int maxRequests;
        int windowSeconds;
        RateLimitRule(int maxRequests, int windowSeconds) {
            this.maxRequests = maxRequests;
            this.windowSeconds = windowSeconds;
        }
    }

    public RateLimitInterceptor(@Autowired(required = false) StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplateOpt = Optional.ofNullable(stringRedisTemplate);

        RATE_LIMIT_RULES.put("/api/email/send-code", new RateLimitRule(3, 60));
        RATE_LIMIT_RULES.put("/api/goods/upload", new RateLimitRule(20, 60));
        RATE_LIMIT_RULES.put("/api/banner/upload", new RateLimitRule(20, 60));
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String path = request.getRequestURI();
        log.info("[RateLimit] >>> 进入限流拦截器 URI={}", path);

        // 公开接口直接放行，不进行限流
        if (path.startsWith("/api/email/") ||
            path.startsWith("/api/unified/") ||
            path.startsWith("/api/user/public/") ||
            path.startsWith("/api/admin/login") ||
            path.startsWith("/api/admin/register") ||
            path.startsWith("/api/admin/captcha") ||
            path.startsWith("/api/user/login") ||
            path.startsWith("/api/user/register") ||
            path.startsWith("/swagger-ui") ||
            path.startsWith("/v3/api-docs") ||
            path.startsWith("/uploads/")) {
            log.info("[RateLimit] 公开接口，跳过限流: {}", path);
            return true;
        }

        RateLimitRule matchedRule = null;

        for (Map.Entry<String, RateLimitRule> entry : RATE_LIMIT_RULES.entrySet()) {
            if (path.startsWith(entry.getKey())) {
                matchedRule = entry.getValue();
                break;
            }
        }

        if (matchedRule == null) {
            log.info("[RateLimit] 无限流规则匹配，放行: {}", path);
            return true;
        }

        log.info("[RateLimit] 命中限流规则: path={} maxRequests={} windowSeconds={}", path, matchedRule.maxRequests, matchedRule.windowSeconds);

        String clientIp = getClientIp(request);
        String redisKey = "rate_limit:" + path + ":" + clientIp;

        try {
            if (stringRedisTemplateOpt.isPresent()) {
                StringRedisTemplate template = stringRedisTemplateOpt.get();
                Long count = template.opsForValue().increment(redisKey);
                if (count != null && count == 1) {
                    template.expire(redisKey, matchedRule.windowSeconds, TimeUnit.SECONDS);
                }

                if (count != null && count > matchedRule.maxRequests) {
                    log.warn("请求频率限制: ip={}, path={}, count={}", clientIp, path, count);
                    throw new CustomException(ResultCodeEnum.RATE_LIMIT_EXCEEDED);
                }
            } else {
                log.warn("Redis 不可用，跳过限流: {}", path);
            }
        } catch (CustomException e) {
            throw e;
        } catch (Exception e) {
            log.error("Redis 限流异常，放行请求: {}", e.getMessage());
        }

        return true;
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }
}
