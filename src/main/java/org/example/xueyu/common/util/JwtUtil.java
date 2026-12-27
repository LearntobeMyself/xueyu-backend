package org.example.xueyu.common.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtUtil {

    // token 类型声明
    private static final String CLAIM_TYPE = "type";
    public static final String TYPE_ACCESS = "access";
    public static final String TYPE_REFRESH = "refresh";
    public static final String ISSUER = "xueyu";
    public static final String AUDIENCE_ACCESS = "xueyu-api";
    public static final String AUDIENCE_REFRESH = "xueyu-refresh";

    /**
     * WebSocket 握手配置器由容器反射创建，不能注入 Spring Bean。
     * 仅供该路径读取已初始化的单例。
     */
    private static volatile JwtUtil instance;

    private final SecretKey secretKey;
    private final long expirationMillis;
    private final long refreshExpirationMillis;

    public JwtUtil(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiration:7200}") long expirationSeconds,
            @Value("${jwt.refresh-expiration:604800}") long refreshExpirationSeconds) {
        byte[] secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < 32) {
            throw new IllegalStateException("jwt.secret 至少需要 32 字节，当前无法签发令牌");
        }
        this.secretKey = Keys.hmacShaKeyFor(secretBytes);
        this.expirationMillis = expirationSeconds * 1000L;
        this.refreshExpirationMillis = refreshExpirationSeconds * 1000L;
    }

    @PostConstruct
    void registerForNonSpringCallers() {
        instance = this;
    }

    public static JwtUtil getInstance() {
        JwtUtil current = instance;
        if (current == null) {
            throw new IllegalStateException("JwtUtil 尚未作为 Spring Bean 初始化");
        }
        return current;
    }

    /**
     * 生成 JWT Token（访问令牌）
     */
    public String generateToken(String personId) {
        return buildToken(personId, expirationMillis, TYPE_ACCESS);
    }

    /**
     * 生成刷新令牌
     */
    public String generateRefreshToken(String personId) {
        return buildToken(personId, refreshExpirationMillis, TYPE_REFRESH);
    }

    private String buildToken(String personId, long expirationTime, String type) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + expirationTime);
        String audience = TYPE_REFRESH.equals(type) ? AUDIENCE_REFRESH : AUDIENCE_ACCESS;

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(ISSUER)
                .audience().add(audience).and()
                .subject(personId)
                .claim(CLAIM_TYPE, type)
                .issuedAt(now)
                .expiration(expiration)
                .signWith(secretKey)
                .compact();
    }

    /**
     * 判断 token 是否为刷新令牌
     */
    public boolean isAccessToken(String token) {
        return matchesTypeAndAudience(token, TYPE_ACCESS, AUDIENCE_ACCESS);
    }

    /**
     * 判断 token 是否为刷新令牌。刷新令牌只能用于 /auth/refresh。
     */
    public boolean isRefreshToken(String token) {
        return matchesTypeAndAudience(token, TYPE_REFRESH, AUDIENCE_REFRESH);
    }

    private boolean matchesTypeAndAudience(String token, String type, String audience) {
        try {
            Claims claims = parseToken(token);
            return type.equals(claims.get(CLAIM_TYPE, String.class))
                    && claims.getAudience() != null
                    && claims.getAudience().contains(audience);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 访问令牌过期时间（秒），与登录响应 expiresIn 使用同一配置。
     */
    public int getAccessExpirationSeconds() {
        return (int) (expirationMillis / 1000);
    }

    /**
     * 获取刷新令牌过期时间（毫秒）
     */
    public long getRefreshExpirationMillis() {
        return refreshExpirationMillis;
    }

    /**
     * 解析 JWT Token
     */
    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .requireIssuer(ISSUER)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * 从 Token 中获取用户 ID
     */
    public String getPersonIdFromToken(String token) {
        Claims claims = parseToken(token);
        return claims.getSubject();
    }

    /**
     * 验证 Token 是否有效
     */
    public boolean validateToken(String token) {
        try {
            parseToken(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
