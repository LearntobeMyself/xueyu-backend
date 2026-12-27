package org.example.xueyu.common.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtUtilTest {

    private static final String SECRET = "change_me";

    @Test
    void signsAndParsesAccessTokenWithInjectedSecret() {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 7200, 604800);

        String token = jwtUtil.generateToken("u001");
        Claims claims = jwtUtil.parseToken(token);

        assertEquals("u001", claims.getSubject());
        assertEquals(JwtUtil.TYPE_ACCESS, claims.get("type", String.class));
        assertEquals(JwtUtil.ISSUER, claims.getIssuer());
        assertTrue(claims.getAudience().contains(JwtUtil.AUDIENCE_ACCESS));
        assertNotNull(claims.getId());
        assertEquals(7200, jwtUtil.getAccessExpirationSeconds());
        assertTrue(jwtUtil.isAccessToken(token));
        assertFalse(jwtUtil.isRefreshToken(token));
    }

    @Test
    void refreshTokenKeepsTypeAndRejectsOtherSecret() {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 7200, 604800);
        JwtUtil otherKey = new JwtUtil("another-jwt-secret-key-at-least-32-bytes", 7200, 604800);

        String refreshToken = jwtUtil.generateRefreshToken("u001");
        Claims claims = jwtUtil.parseToken(refreshToken);

        assertTrue(jwtUtil.isRefreshToken(refreshToken));
        assertFalse(jwtUtil.isAccessToken(refreshToken));
        assertTrue(claims.getAudience().contains(JwtUtil.AUDIENCE_REFRESH));
        assertNotEquals(jwtUtil.parseToken(jwtUtil.generateToken("u001")).getId(), claims.getId());
        assertEquals(604800, jwtUtil.getRefreshExpirationMillis() / 1000);
        assertFalse(otherKey.validateToken(refreshToken));
    }

    @Test
    void rejectsTokenWithoutIssuer() {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 7200, 604800);
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        String legacy = Jwts.builder()
                .subject("u001")
                .claim("type", JwtUtil.TYPE_ACCESS)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(key)
                .compact();

        assertFalse(jwtUtil.validateToken(legacy));
        assertFalse(jwtUtil.isAccessToken(legacy));
    }

    @Test
    void rejectsSecretShorterThan32Bytes() {
        assertThrows(IllegalStateException.class, () -> new JwtUtil("too-short", 7200, 604800));
    }
}
