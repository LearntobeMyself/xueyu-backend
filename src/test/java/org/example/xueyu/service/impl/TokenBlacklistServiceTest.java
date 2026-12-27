package org.example.xueyu.service.impl;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.concurrent.TimeUnit;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TokenBlacklistServiceTest {

    @Test
    void blacklistStoresJtiWithRemainingTtl() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> ops = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(ops);
        TokenBlacklistService service = new TokenBlacklistService(redis);

        service.blacklist("jti-1", 1500);

        verify(ops).set(eq("jwt:blacklist:jti-1"), eq("1"), eq(1500L), eq(TimeUnit.MILLISECONDS));
    }

    @Test
    void rememberPairStoresRefreshJtiUnderAccessJti() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> ops = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(ops);
        TokenBlacklistService service = new TokenBlacklistService(redis);

        service.rememberPair("access-jti", "refresh-jti", 1_700_000_000_000L, "2024091204005", 7200_000);

        verify(ops).set(
                eq("jwt:pair:access-jti"),
                eq("refresh-jti:1700000000000:2024091204005"),
                eq(7_200_000L),
                eq(TimeUnit.MILLISECONDS));
    }

    @Test
    void ignoresBlankJtiAndNonPositiveTtl() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> ops = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(ops);
        TokenBlacklistService service = new TokenBlacklistService(redis);

        service.blacklist(" ", 1500);
        service.blacklist("jti-1", 0);

        verify(ops, never()).set(anyString(), anyString(), anyLong(), eq(TimeUnit.MILLISECONDS));
    }

    @Test
    void isBlacklistedReadsRedisKey() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        when(redis.hasKey("jwt:blacklist:jti-1")).thenReturn(true);
        TokenBlacklistService service = new TokenBlacklistService(redis);

        org.junit.jupiter.api.Assertions.assertTrue(service.isBlacklisted("jti-1"));
        org.junit.jupiter.api.Assertions.assertFalse(service.isBlacklisted(" "));
    }
}
