package org.example.xueyu.config;

import org.example.xueyu.common.util.JwtUtil;
import org.example.xueyu.mapper.UserMapper;
import org.example.xueyu.service.impl.TokenBlacklistService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtAuthenticationFilterTest {

    private static final String SECRET = "change_me";

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void refreshTokenDoesNotAuthenticateBusinessRequest() throws Exception {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 7200, 604800);
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(
                new TokenBlacklistService(mock(StringRedisTemplate.class)), mock(UserMapper.class), jwtUtil);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/home");
        request.addHeader("Authorization", "Bearer " + jwtUtil.generateRefreshToken("2024091204005"));

        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> {
        });

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void accessTokenAuthenticatesBusinessRequest() throws Exception {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 7200, 604800);
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(
                new TokenBlacklistService(mock(StringRedisTemplate.class)), mock(UserMapper.class), jwtUtil);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/home");
        request.addHeader("Authorization", "Bearer " + jwtUtil.generateToken("2024091204005"));

        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> {
        });

        assertEquals("2024091204005", SecurityContextHolder.getContext().getAuthentication().getPrincipal());
    }

    @Test
    void blacklistedAccessTokenDoesNotAuthenticate() throws Exception {
        JwtUtil jwtUtil = new JwtUtil(SECRET, 7200, 604800);
        String token = jwtUtil.generateToken("2024091204005");
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        when(redis.hasKey("jwt:blacklist:" + jwtUtil.parseToken(token).getId())).thenReturn(true);
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(
                new TokenBlacklistService(redis), mock(UserMapper.class), jwtUtil);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/home");
        request.addHeader("Authorization", "Bearer " + token);

        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> {
        });

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }
}
