package org.example.xueyu.service;

import org.example.xueyu.model.entity.User;
import org.example.xueyu.model.dto.request.auth.AuthRegisterRequest;
import org.example.xueyu.model.dto.request.auth.AuthLoginRequest;
import org.example.xueyu.model.dto.request.auth.AuthRefreshRequest;
import org.example.xueyu.model.dto.response.auth.AuthLoginResponse;

public interface UserService {

    /**
     * 用户注册
     */
    void register(AuthRegisterRequest request);

    /**
     * 用户登录
     */
    AuthLoginResponse login(AuthLoginRequest request);

    /**
     * 使用刷新令牌换取新的访问令牌
     */
    AuthLoginResponse refresh(AuthRefreshRequest request);

    /**
     * 根据用户ID获取用户信息
     */
    User getUserByPersonId(String personId);

    /**
     * 登出并使该 token 失效（幂等：重复调用不报错）
     *
     * @param token 原始 JWT 字符串（不包含 Bearer 前缀）
     */
    void logout(String token);
}
