package org.example.xueyu.config;

import org.example.xueyu.common.util.JwtUtil;
import org.example.xueyu.mapper.UserMapper;
import org.example.xueyu.model.entity.User;
import org.example.xueyu.service.impl.TokenBlacklistService;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(JwtAuthenticationFilter.class);
    public static final String CURRENT_JWT_TOKEN_ATTR = "CURRENT_JWT_TOKEN";

    /** Spring Security 角色常量：数据库中「管理员/超级管理员」映射为 ROLE_ADMIN */
    public static final String ROLE_ADMIN = "ROLE_ADMIN";
    public static final String ROLE_USER = "ROLE_USER";

    private final TokenBlacklistService tokenBlacklistService;
    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;

    public JwtAuthenticationFilter(TokenBlacklistService tokenBlacklistService, UserMapper userMapper, JwtUtil jwtUtil) {
        this.tokenBlacklistService = tokenBlacklistService;
        this.userMapper = userMapper;
        this.jwtUtil = jwtUtil;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) throws ServletException {
        String path = request.getRequestURI();

        // 放行 Swagger/Knife4j 相关路径
        if (path.startsWith("/doc.html") ||
                path.startsWith("/swagger-ui") ||
                path.startsWith("/v3/api-docs") ||
                path.startsWith("/webjars") ||
                path.equals("/favicon.ico")) {
            return true;
        }

        // 放行认证相关路径
        if (path.startsWith("/auth/register") ||
                path.startsWith("/auth/login") ||
                path.startsWith("/auth/refresh")) {
            return true;
        }

        // 放行自习室和座位查询路径
        if (path.startsWith("/room/list") ||
                path.startsWith("/seat/list") ||
                path.startsWith("/seat/detail")) {
            return true;
        }

        // 只跳过握手地址。换票接口 /websocket/ticket 仍走访问令牌校验。
        if ("/websocket".equals(path) || path.endsWith("/websocket")) {
            return true;
        }


        return false;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        // 从请求头中获取 Token
        String path = request.getRequestURI();
        String authorizationHeader = request.getHeader("Authorization");
        String token = null;
        String personId = null;

        if (authorizationHeader == null || authorizationHeader.isBlank()) {
            logger.debug("JWT认证跳过：Authorization为空，path={}", path);
        } else if (!authorizationHeader.startsWith("Bearer ")) {
            logger.debug("JWT认证失败：Authorization非Bearer格式，path={}, headerPrefix={}",
                    path, authorizationHeader.substring(0, Math.min(12, authorizationHeader.length())));
        }

        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
            token = authorizationHeader.substring(7).trim();
            if (token.isEmpty()) {
                logger.debug("JWT认证失败：Bearer后token为空，path={}", path);
                chain.doFilter(request, response);
                return;
            }

            if (!jwtUtil.isAccessToken(token)) {
                logger.debug("JWT认证失败：拒绝非访问令牌，path={}", path);
                SecurityContextHolder.clearContext();
                chain.doFilter(request, response);
                return;
            }

            try {
                String jti = jwtUtil.parseToken(token).getId();
                if (tokenBlacklistService.isBlacklisted(jti)) {
                    logger.debug("JWT认证失败：token命中黑名单，path={}, jti={}", path, jti);
                    SecurityContextHolder.clearContext();
                    chain.doFilter(request, response);
                    return;
                }
                personId = jwtUtil.getPersonIdFromToken(token);
            } catch (Exception e) {
                // Token 解析失败，继续执行过滤器链
                logger.debug("JWT认证失败：Token解析异常，path={}, reason={}", path, e.getMessage());
            }
        }

        // 如果 Token 有效且用户未认证
        if (personId != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            // 创建认证对象（携带角色权限，供 /admin/** 的 RBAC 校验使用）
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(personId, null, buildAuthorities(personId));
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

            // 设置认证信息到上下文
            SecurityContextHolder.getContext().setAuthentication(authentication);
            // 保存当前请求通过校验的 token，供后续业务层使用
            request.setAttribute(CURRENT_JWT_TOKEN_ATTR, token);
            logger.debug("JWT认证成功：path={}, personId={}", path, personId);
        }

        // 继续执行过滤器链
        chain.doFilter(request, response);
    }

    /**
     * 根据数据库中的用户角色构建权限列表：
     * 「管理员/超级管理员」 -> ROLE_ADMIN，其余 -> ROLE_USER
     */
    private List<SimpleGrantedAuthority> buildAuthorities(String personId) {
        User user = userMapper.selectByPersonId(personId);
        String role = (user == null || user.getRole() == null) ? "" : user.getRole();
        if ("管理员".equals(role) || "超级管理员".equals(role)) {
            return List.of(new SimpleGrantedAuthority(ROLE_ADMIN));
        }
        return List.of(new SimpleGrantedAuthority(ROLE_USER));
    }
}