package org.example.xueyu.service.impl;

import jakarta.annotation.PostConstruct;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * 已撤销令牌按 jti 写入 Redis，TTL 为令牌剩余有效期。
 * 同时签发的刷新令牌 jti 也写入 Redis，登出时一并撤销。
 */
@Service
public class TokenBlacklistService {

    static final String KEY_PREFIX = "jwt:blacklist:";
    static final String PAIR_PREFIX = "jwt:pair:";

    private final StringRedisTemplate redis;

    /**
     * WebSocket 握手配置器由容器反射创建，不能注入 Spring Bean。
     */
    private static volatile TokenBlacklistService instance;

    public TokenBlacklistService(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @PostConstruct
    void registerForNonSpringCallers() {
        instance = this;
    }

    public static TokenBlacklistService getInstance() {
        TokenBlacklistService current = instance;
        if (current == null) {
            throw new IllegalStateException("TokenBlacklistService 尚未初始化");
        }
        return current;
    }

    public boolean isBlacklisted(String jti) {
        if (jti == null || jti.isBlank()) {
            return false;
        }
        return Boolean.TRUE.equals(redis.hasKey(KEY_PREFIX + jti));
    }

    /**
     * 将 jti 加入黑名单。ttlMillis 为令牌剩余有效期，过期后键自动删除。
     */
    public void blacklist(String jti, long ttlMillis) {
        if (jti == null || jti.isBlank() || ttlMillis <= 0) {
            return;
        }
        redis.opsForValue().set(KEY_PREFIX + jti, "1", ttlMillis, TimeUnit.MILLISECONDS);
    }

    /**
     * 记录本次签发的刷新令牌。值为 refreshJti、过期时间戳和 personId，TTL 与访问令牌剩余有效期相同。
     */
    public void rememberPair(String accessJti, String refreshJti, long refreshExpiresAtMillis, String personId, long ttlMillis) {
        if (accessJti == null || accessJti.isBlank()
                || refreshJti == null || refreshJti.isBlank()
                || personId == null || personId.isBlank()
                || ttlMillis <= 0) {
            return;
        }
        String value = refreshJti + ":" + refreshExpiresAtMillis + ":" + personId;
        redis.opsForValue().set(PAIR_PREFIX + accessJti, value, ttlMillis, TimeUnit.MILLISECONDS);
    }

    /**
     * 取出并删除配对记录。重复登出时返回 null。
     */
    public String forgetPair(String accessJti) {
        if (accessJti == null || accessJti.isBlank()) {
            return null;
        }
        String key = PAIR_PREFIX + accessJti;
        String value = redis.opsForValue().get(key);
        if (value != null) {
            redis.delete(key);
        }
        return value;
    }
}
