package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.jsonwebtoken.Claims;
import org.example.xueyu.common.result.ResultCode;
import org.example.xueyu.common.util.JwtUtil;
import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.mapper.PointsRankingMapper;
import org.example.xueyu.model.entity.PointsRanking;
import org.example.xueyu.model.entity.User;
import org.example.xueyu.model.dto.request.auth.AuthRegisterRequest;
import org.example.xueyu.model.dto.request.auth.AuthLoginRequest;
import org.example.xueyu.model.dto.request.auth.AuthRefreshRequest;
import org.example.xueyu.model.dto.response.auth.AuthLoginResponse;
import org.example.xueyu.service.impl.TokenBlacklistService;
import org.example.xueyu.service.UserService;
import org.example.xueyu.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.Date;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Service
public class UserServiceImpl implements UserService {

    private static final Logger logger = LoggerFactory.getLogger(UserServiceImpl.class);
    
    @Autowired
    private UserMapper userMapper;
    
    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Autowired
    private TokenBlacklistService tokenBlacklistService;

    @Autowired
    private PointsRankingMapper pointsRankingMapper;

    @Autowired
    private JwtUtil jwtUtil;

    @Override
    @Transactional
    public void register(AuthRegisterRequest request) {
        logger.info("用户注册开始，personId: {}", request.getPersonId());
        
        // 1. 验证密码是否一致
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            logger.warn("密码与确认密码不一致，personId: {}", request.getPersonId());
            throw new BusinessException("密码与确认密码不一致");
        }
        
        // 2. 检查用户是否已存在
        User existingUser = userMapper.selectByPersonId(request.getPersonId());
        if (existingUser != null) {
            logger.warn("用户已存在，personId: {}", request.getPersonId());
            throw new BusinessException("用户已存在");
        }
        
        // 3. 检查手机号是否已被使用
        User existingPhoneUser = userMapper.selectByPhone(request.getPhone());
        if (existingPhoneUser != null) {
            logger.warn("手机号已被注册，phone: {}", request.getPhone());
            throw new BusinessException("手机号已被注册");
        }
        
        // 4. 密码加密
        String encryptedPassword = passwordEncoder.encode(request.getPassword());
        
        // 5. 获取当前赛季名称（从已有用户中获取，如果没有则使用默认值）
        String currentSeasonName = getCurrentSeasonName();
        
        // 6. 创建用户对象
        User user = new User();
        user.setPersonId(request.getPersonId());
        user.setRealName(request.getRealName());
        user.setPassword(encryptedPassword);
        user.setPhone(request.getPhone());
        user.setCreditScore(100); // 初始信用分
        user.setRole("普通用户"); // 默认角色
        user.setRegisterTime(LocalDateTime.now()); // 注册时间
        user.setSeasonName(currentSeasonName); // 当前赛季名称
        user.setPersonalPoints(0); // 赛季个人积分
        user.setTotalStudyTime(java.math.BigDecimal.ZERO); // 总学习时长
        user.setTotalPomodoro(0); // 总番茄钟数量
        user.setTotalStudyDay(0); // 总学习天数
        user.setTotalTodo(0); // 总待办任务数
        user.setConsecutiveDays(0); // 连续打卡天数
        
        // 7. 保存用户到数据库
        int result = userMapper.insert(user);
        if (result != 1) {
            logger.error("用户注册失败，保存用户到数据库失败，personId: {}", request.getPersonId());
            throw new BusinessException("注册失败，请稍后重试");
        }
        
        // 8. 初始化用户积分排名记录
        try {
            initializeUserPointsRanking(request.getPersonId(), currentSeasonName);
        } catch (Exception e) {
            logger.error("初始化用户积分排名失败，personId: {}, error: {}", request.getPersonId(), e.getMessage());
            // 不影响注册流程，只记录日志
        }
        
        logger.info("用户注册成功，personId: {}", request.getPersonId());
    }

    @Override
    public AuthLoginResponse login(AuthLoginRequest request) {
        logger.info("用户登录开始，personId: {}", request.getPersonId());
        
        // 1. 查找用户
        User user = userMapper.selectByPersonId(request.getPersonId());
        if (user == null) {
            logger.warn("用户不存在，personId: {}", request.getPersonId());
            throw new BusinessException("用户名或密码错误");
        }
        
        // 2. 验证密码
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            logger.warn("密码错误，personId: {}", request.getPersonId());
            throw new BusinessException("用户名或密码错误");
        }
        
        // 3. 生成JWT token（访问令牌 + 刷新令牌）
        String token = jwtUtil.generateToken(user.getPersonId());
        String refreshToken = jwtUtil.generateRefreshToken(user.getPersonId());
        rememberTokenPair(token, refreshToken);

        // 4. 构建响应
        AuthLoginResponse response = new AuthLoginResponse();
        response.setAccessToken(token);
        response.setRefreshToken(refreshToken);
        response.setExpiresIn(jwtUtil.getAccessExpirationSeconds());
        response.setRefreshExpiresIn((int) (jwtUtil.getRefreshExpirationMillis() / 1000));
        response.setPersonId(user.getPersonId());
        response.setRole(user.getRole());

        logger.info("用户登录成功，personId: {}", user.getPersonId());
        return response;
    }

    /**
     * 使用刷新令牌换取新的访问令牌（旧刷新令牌一次性作废）
     */
    @Override
    public AuthLoginResponse refresh(AuthRefreshRequest request) {
        String refreshToken = request.getRefreshToken();

        // 1. 基础校验：必须是有效的刷新令牌
        if (!jwtUtil.validateToken(refreshToken) || !jwtUtil.isRefreshToken(refreshToken)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "刷新令牌无效或已过期");
        }

        // 2. 防重放：已使用过（登出/换新）的刷新令牌直接拒绝
        if (tokenBlacklistService.isBlacklisted(jwtUtil.parseToken(refreshToken).getId())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "刷新令牌已失效，请重新登录");
        }

        // 3. 解析用户并确认仍然存在
        String personId;
        try {
            personId = jwtUtil.getPersonIdFromToken(refreshToken);
        } catch (Exception e) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "刷新令牌无效或已过期");
        }
        User user = userMapper.selectByPersonId(personId);
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "用户不存在或已被删除");
        }

        // 4. 旧刷新令牌立即作废（剩余有效期内存入黑名单），签发新令牌对
        try {
            Claims claims = jwtUtil.parseToken(refreshToken);
            Date expiration = claims.getExpiration();
            blacklistUntilExpiry(refreshToken, expiration);
        } catch (Exception ignored) {
            // 解析失败在上面已拦截，这里不会走到
        }

        AuthLoginResponse response = new AuthLoginResponse();
        String accessToken = jwtUtil.generateToken(personId);
        String newRefreshToken = jwtUtil.generateRefreshToken(personId);
        rememberTokenPair(accessToken, newRefreshToken);
        response.setAccessToken(accessToken);
        response.setRefreshToken(newRefreshToken);
        response.setExpiresIn(jwtUtil.getAccessExpirationSeconds());
        response.setRefreshExpiresIn((int) (jwtUtil.getRefreshExpirationMillis() / 1000));
        response.setPersonId(user.getPersonId());
        response.setRole(user.getRole());
        return response;
    }

    /**
     * 将当前JWT加入黑名单，实现"登出=撤销token"。
     */

    @Override
    public void logout(String token) {
        if (!jwtUtil.isAccessToken(token)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "未授权：Token无效或已过期");
        }

        try {
            Claims claims = jwtUtil.parseToken(token);
            blacklistUntilExpiry(token, claims.getExpiration());
            revokePairedRefreshToken(claims.getId(), claims.getSubject());
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "未授权：Token无效或已过期");
        }
    }

    private void rememberTokenPair(String accessToken, String refreshToken) {
        Claims accessClaims = jwtUtil.parseToken(accessToken);
        Claims refreshClaims = jwtUtil.parseToken(refreshToken);
        long ttlMillis = accessClaims.getExpiration().getTime() - System.currentTimeMillis();
        tokenBlacklistService.rememberPair(
                accessClaims.getId(),
                refreshClaims.getId(),
                refreshClaims.getExpiration().getTime(),
                accessClaims.getSubject(),
                ttlMillis);
    }

    private void revokePairedRefreshToken(String accessJti, String personId) {
        String paired = tokenBlacklistService.forgetPair(accessJti);
        if (paired == null) {
            return;
        }
        String[] parts = paired.split(":", 3);
        if (parts.length != 3 || !personId.equals(parts[2])) {
            return;
        }
        try {
            long expiresAt = Long.parseLong(parts[1]);
            long ttlMillis = expiresAt - System.currentTimeMillis();
            tokenBlacklistService.blacklist(parts[0], ttlMillis);
        } catch (NumberFormatException ignored) {
            return;
        }
    }

    private void blacklistUntilExpiry(String token, Date expiration) {
        String jti = jwtUtil.parseToken(token).getId();
        if (jti == null || jti.isBlank() || expiration == null || tokenBlacklistService.isBlacklisted(jti)) {
            return;
        }
        long ttlMillis = expiration.getTime() - System.currentTimeMillis();
        if (ttlMillis > 0) {
            tokenBlacklistService.blacklist(jti, ttlMillis);
        }
    }


    @Override
    public User getUserByPersonId(String personId) {
        return userMapper.selectByPersonId(personId);
    }

    /**
     * 初始化用户积分排名记录
     * @param personId 用户ID
     * @param seasonName 赛季名称
     */
    private void initializeUserPointsRanking(String personId, String seasonName) {
        if (seasonName == null || seasonName.isEmpty()) {
            logger.warn("赛季名称为空，跳过初始化积分排名，personId: {}", personId);
            return;
        }

        // 检查是否已存在积分排名记录
        LambdaQueryWrapper<PointsRanking> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PointsRanking::getSeasonName, seasonName)
               .eq(PointsRanking::getPersonId, personId);
        
        PointsRanking existing = pointsRankingMapper.selectOne(wrapper);
        if (existing != null) {
            logger.info("用户积分排名记录已存在，跳过初始化，personId: {}, seasonName: {}", personId, seasonName);
            return;
        }

        // 创建新的积分排名记录
        PointsRanking ranking = new PointsRanking();
        ranking.setSeasonName(seasonName);
        ranking.setPersonId(personId);
        ranking.setPoints(0); // 初始积分为0
        ranking.setRank(0); // 排名稍后统一计算
        
        pointsRankingMapper.insert(ranking);
        logger.info("用户积分排名记录初始化成功，personId: {}, seasonName: {}", personId, seasonName);
    }

    /**
     * 获取当前赛季名称
     * 从数据库中已有用户获取赛季名称，如果没有则使用默认值
     * @return 当前赛季名称
     */
    private String getCurrentSeasonName() {
        // 查询任意一个已有用户的赛季名称
        User existingUser = userMapper.selectOne(new LambdaQueryWrapper<User>().last("LIMIT 1"));
        if (existingUser != null && existingUser.getSeasonName() != null && !existingUser.getSeasonName().isEmpty()) {
            logger.info("从已有用户获取赛季名称: {}", existingUser.getSeasonName());
            return existingUser.getSeasonName();
        }
        
        // 如果数据库为空，使用默认赛季名称
        String defaultSeasonName = "2024春季赛季";
        logger.info("数据库为空，使用默认赛季名称: {}", defaultSeasonName);
        return defaultSeasonName;
    }
}
