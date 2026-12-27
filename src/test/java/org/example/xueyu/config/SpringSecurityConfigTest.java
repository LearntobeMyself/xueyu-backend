package org.example.xueyu.config;

import jakarta.servlet.Filter;
import org.example.xueyu.common.util.JwtUtil;
import org.example.xueyu.mapper.UserMapper;
import org.example.xueyu.service.impl.TokenBlacklistService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.web.cors.CorsConfiguration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

@SpringJUnitConfig(SpringSecurityConfigTest.TestBeans.class)
@TestPropertySource(properties = {
        "xueyu.cors.allowed-origins=http://localhost:5173",
        "springdoc.api-docs.enabled=false"
})
class SpringSecurityConfigTest {

    @Autowired
    private FilterChainProxy filterChainProxy;

    @Test
    void listedOriginIsEchoedAndUnknownOriginIsRejected() {
        CorsConfiguration cors = SpringSecurityConfig
                .corsConfigurationSourceFor("http://localhost:5173, http://127.0.0.1:3000")
                .getCorsConfiguration(new MockHttpServletRequest());

        assertEquals("http://localhost:5173", cors.checkOrigin("http://localhost:5173"));
        assertEquals("http://127.0.0.1:3000", cors.checkOrigin("http://127.0.0.1:3000"));
        assertNull(cors.checkOrigin("https://evil.example"));
        assertNull(cors.checkOrigin("*"));
    }

    @Test
    void patchIsAllowedForBrowserPreflight() {
        CorsConfiguration cors = SpringSecurityConfig
                .corsConfigurationSourceFor("http://localhost:5173")
                .getCorsConfiguration(new MockHttpServletRequest());

        assertTrue(cors.getAllowedMethods().contains("PATCH"));
    }

    @Test
    void wildcardOrBlankOriginListFailsClosed() {
        assertThrows(IllegalStateException.class, () -> SpringSecurityConfig.corsConfigurationSourceFor("*"));
        assertThrows(IllegalStateException.class, () -> SpringSecurityConfig.corsConfigurationSourceFor("  "));
        assertThrows(IllegalStateException.class, () -> SpringSecurityConfig.corsConfigurationSourceFor(null));
    }

    @Test
    void formLoginAndHttpBasicAreDisabled() {
        boolean hasFormLogin = filters().stream().anyMatch(UsernamePasswordAuthenticationFilter.class::isInstance);
        boolean hasHttpBasic = filters().stream().anyMatch(BasicAuthenticationFilter.class::isInstance);

        assertFalse(hasFormLogin);
        assertFalse(hasHttpBasic);
    }

    @Test
    void swaggerPathRequiresAuthenticationWhenDocsAreClosed() throws Exception {
        MockHttpServletResponse response = dispatch("GET", "/v3/api-docs");

        assertEquals(401, response.getStatus());
        assertNull(response.getHeader("WWW-Authenticate"));
    }

    @Test
    void websocketTicketEndpointRequiresAuthentication() throws Exception {
        MockHttpServletResponse response = dispatch("POST", "/websocket/ticket");

        assertEquals(401, response.getStatus());
    }

    @Test
    void websocketHandshakeStaysAnonymous() throws Exception {
        MockHttpServletResponse response = dispatch("GET", "/websocket");

        assertEquals(200, response.getStatus());
        assertEquals("reached", response.getContentAsString());
    }

    @Test
    void healthCheckStaysAnonymous() throws Exception {
        MockHttpServletResponse response = dispatch("GET", "/actuator/health");

        assertEquals(200, response.getStatus());
        assertEquals("reached", response.getContentAsString());
    }

    @Test
    void preflightUsesOriginWhitelist() throws Exception {
        MockHttpServletRequest allowed = preflight("http://localhost:5173");
        MockHttpServletResponse allowedResponse = new MockHttpServletResponse();
        filterChainProxy.doFilter(allowed, allowedResponse, (request, response) -> {
        });
        assertEquals("http://localhost:5173", allowedResponse.getHeader("Access-Control-Allow-Origin"));

        MockHttpServletRequest blocked = preflight("https://evil.example");
        MockHttpServletResponse blockedResponse = new MockHttpServletResponse();
        filterChainProxy.doFilter(blocked, blockedResponse, (request, response) -> {
        });
        assertNull(blockedResponse.getHeader("Access-Control-Allow-Origin"));
    }

    private java.util.List<Filter> filters() {
        return filterChainProxy.getFilterChains().get(0).getFilters();
    }

    private MockHttpServletResponse dispatch(String method, String path) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        request.setServletPath(path);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filterChainProxy.doFilter(request, response, (req, res) -> res.getWriter().write("reached"));
        return response;
    }

    private static MockHttpServletRequest preflight(String origin) {
        MockHttpServletRequest request = new MockHttpServletRequest("OPTIONS", "/auth/login");
        request.setServletPath("/auth/login");
        request.addHeader("Origin", origin);
        request.addHeader("Access-Control-Request-Method", "POST");
        return request;
    }

    @Configuration
    @Import(SpringSecurityConfig.class)
    static class TestBeans {

        @Bean
        TokenBlacklistService tokenBlacklistService() {
            return new TokenBlacklistService(mock(StringRedisTemplate.class));
        }

        @Bean
        UserMapper userMapper() {
            return mock(UserMapper.class);
        }

        @Bean
        JwtUtil jwtUtil() {
            return new JwtUtil("change_me", 7200, 604800);
        }

        @Bean
        AuthenticationEntryPoint authenticationEntryPoint() {
            return (request, response, authException) -> response.setStatus(401);
        }

        @Bean
        AccessDeniedHandler accessDeniedHandler() {
            return (request, response, accessDeniedException) -> response.setStatus(403);
        }
    }
}
