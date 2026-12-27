package org.example.xueyu.service.impl;

import jakarta.annotation.PostConstruct;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

/**
 * WebSocket 握手用的一次性票据。只保存在 Redis，过期或使用后即失效，不能代替访问令牌。
 */
@Service
public class WebSocketTicketService {

    static final String KEY_PREFIX = "ws:ticket:";
    static final long TTL_SECONDS = 60;

    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * 握手配置器由容器反射创建，不能注入 Spring Bean。
     */
    private static volatile WebSocketTicketService instance;

    private final StringRedisTemplate redis;

    public WebSocketTicketService(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @PostConstruct
    void registerForNonSpringCallers() {
        instance = this;
    }

    public static WebSocketTicketService getInstance() {
        WebSocketTicketService current = instance;
        if (current == null) {
            throw new IllegalStateException("WebSocketTicketService 尚未初始化");
        }
        return current;
    }

    public IssuedTicket issue(String personId) {
        if (personId == null || personId.isBlank()) {
            throw new IllegalArgumentException("personId 不能为空");
        }
        String ticket = newTicket();
        redis.opsForValue().set(KEY_PREFIX + ticket, personId, TTL_SECONDS, TimeUnit.SECONDS);
        return new IssuedTicket(ticket, TTL_SECONDS);
    }

    /**
     * 取出并删除票据。重复使用或已过期时返回 null。
     */
    public String consume(String ticket) {
        if (ticket == null || ticket.isBlank()) {
            return null;
        }
        return redis.opsForValue().getAndDelete(KEY_PREFIX + ticket);
    }

    private static String newTicket() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public record IssuedTicket(String ticket, long expiresIn) {
    }
}
