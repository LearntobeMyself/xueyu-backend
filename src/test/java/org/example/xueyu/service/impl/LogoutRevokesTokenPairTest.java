package org.example.xueyu.service.impl;

import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.common.util.JwtUtil;
import org.example.xueyu.mapper.UserMapper;
import org.example.xueyu.model.dto.request.auth.AuthLoginRequest;
import org.example.xueyu.model.dto.response.auth.AuthLoginResponse;
import org.example.xueyu.model.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LogoutRevokesTokenPairTest {

    private static final String PERSON_ID = "2024091204005";

    private final JwtUtil jwtUtil = new JwtUtil("change_me", 7200, 604800);
    private final Map<String, String> redisStore = new ConcurrentHashMap<>();
    private final TokenBlacklistService tokenBlacklistService = new TokenBlacklistService(redisTemplate(redisStore));

    @Mock
    private UserMapper userMapper;

    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    private UserServiceImpl userService;

    @BeforeEach
    void setUp() {
        userService = new UserServiceImpl();
        ReflectionTestUtils.setField(userService, "jwtUtil", jwtUtil);
        ReflectionTestUtils.setField(userService, "tokenBlacklistService", tokenBlacklistService);
        ReflectionTestUtils.setField(userService, "userMapper", userMapper);
        ReflectionTestUtils.setField(userService, "passwordEncoder", passwordEncoder);
    }

    @Test
    void logoutRevokesAccessAndPairedRefreshToken() {
        User user = new User();
        user.setPersonId(PERSON_ID);
        user.setPassword("hash");
        user.setRole("普通用户");
        when(userMapper.selectByPersonId(PERSON_ID)).thenReturn(user);
        when(passwordEncoder.matches("password1", "hash")).thenReturn(true);

        AuthLoginRequest request = new AuthLoginRequest();
        request.setPersonId(PERSON_ID);
        request.setPassword("password1");
        AuthLoginResponse response = userService.login(request);

        userService.logout(response.getAccessToken());

        assertTrue(tokenBlacklistService.isBlacklisted(jwtUtil.parseToken(response.getAccessToken()).getId()));
        assertTrue(tokenBlacklistService.isBlacklisted(jwtUtil.parseToken(response.getRefreshToken()).getId()));
        userService.logout(response.getAccessToken());
    }

    @Test
    void logoutRejectsRefreshToken() {
        String refreshToken = jwtUtil.generateRefreshToken(PERSON_ID);
        assertThrows(BusinessException.class, () -> userService.logout(refreshToken));
    }

    @SuppressWarnings("unchecked")
    private static StringRedisTemplate redisTemplate(Map<String, String> store) {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> ops = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(ops);
        doAnswer(invocation -> {
            store.put(invocation.getArgument(0), invocation.getArgument(1));
            return null;
        }).when(ops).set(anyString(), anyString(), anyLong(), eq(TimeUnit.MILLISECONDS));
        when(redis.hasKey(anyString())).thenAnswer(invocation -> store.containsKey(invocation.getArgument(0)));
        when(ops.get(anyString())).thenAnswer(invocation -> store.get(invocation.getArgument(0)));
        when(redis.delete(anyString())).thenAnswer(invocation -> store.remove(invocation.getArgument(0)) != null);
        return redis;
    }
}
