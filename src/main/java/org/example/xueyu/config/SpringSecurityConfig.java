package org.example.xueyu.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.example.xueyu.service.impl.TokenBlacklistService;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
public class SpringSecurityConfig {

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${xueyu.cors.allowed-origins}") String allowedOrigins) {
        return corsConfigurationSourceFor(allowedOrigins);
    }

    /**
     * 只接受逗号分隔的明确来源。空名单和 {@code *} 都会拒绝启动，避免再带着凭证反射任意来源。
     */
    static CorsConfigurationSource corsConfigurationSourceFor(String allowedOrigins) {
        List<String> origins = Arrays.stream(allowedOrigins == null ? new String[0] : allowedOrigins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList();
        if (origins.isEmpty() || origins.stream().anyMatch("*"::equals)) {
            throw new IllegalStateException("CORS 来源必须是明确白名单，不能为空或 *");
        }

        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(origins);
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList("*"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   TokenBlacklistService tokenBlacklistService,
                                                   org.example.xueyu.mapper.UserMapper userMapper,
                                                   org.example.xueyu.common.util.JwtUtil jwtUtil,
                                                   AuthenticationEntryPoint authenticationEntryPoint,
                                                   AccessDeniedHandler accessDeniedHandler,
                                                   CorsConfigurationSource corsConfigurationSource,
                                                   @Value("${springdoc.api-docs.enabled:true}") boolean swaggerEnabled) throws Exception {
        http
                .authorizeHttpRequests(auth -> {
                        auth.requestMatchers("/favicon.ico").permitAll();
                        // 文档接口仅在开启 Swagger 时匿名访问；生产关闭后这些路径不再放行
                        if (swaggerEnabled) {
                            auth.requestMatchers(
                                    "/doc.html",
                                    "/swagger-ui.html",
                                    "/swagger-ui/**",
                                    "/v3/api-docs/**",
                                    "/webjars/**"
                            ).permitAll();
                        }
                        auth.requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        // 放行认证相关路径（匿名访问）
                        .requestMatchers(
                                "/auth/register",
                                "/auth/login",
                                "/auth/refresh"
                        ).permitAll()
                        // 放行自习室和座位查询路径（匿名访问）
                        .requestMatchers(
                                "/room/list",
                                "/seat/list",
                                "/seat/detail/**"
                        ).permitAll()
                        // 后台管理接口：仅管理员（数据库角色为「管理员/超级管理员」）可访问
                        .requestMatchers("/admin/**").hasRole(JwtAuthenticationFilter.ROLE_ADMIN.substring(5))
                        // 换票必须登录；握手地址本身仍匿名，身份由一次性票据校验
                        .requestMatchers(HttpMethod.POST, "/websocket/ticket").authenticated()
                        .requestMatchers("/websocket")
                        .permitAll()
                        // 放行上传的静态文件（头像等，<img>标签无法携带Authorization头）
                        .requestMatchers("/uploads/**")
                        .permitAll()
                        // 其他请求需要认证
                        .anyRequest().authenticated();
                })
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .csrf(AbstractHttpConfigurer::disable)
                // 统一处理未认证/无权限返回格式
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                )
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                // 添加JWT认证过滤器
                .addFilterBefore(new JwtAuthenticationFilter(tokenBlacklistService, userMapper, jwtUtil), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}