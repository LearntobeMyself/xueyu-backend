package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.common.result.ResultCode;
import org.example.xueyu.mapper.*;
import org.example.xueyu.model.dto.request.userhome.UserInfoUpdateRequest;
import org.example.xueyu.model.dto.request.userhome.UserPasswordUpdateRequest;
import org.example.xueyu.model.dto.request.userhome.UserPreferenceRequest;
import org.example.xueyu.model.dto.response.userhome.HomeResponse;
import org.example.xueyu.model.dto.response.userhome.UserCreditResponse;
import org.example.xueyu.model.dto.response.userhome.UserInfoResponse;
import org.example.xueyu.model.entity.*;
import org.example.xueyu.service.CalendarService;
import org.example.xueyu.service.UserHomeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class UserHomeServiceImpl implements UserHomeService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private CreditRecordMapper creditRecordMapper;

    @Autowired
    private MedalAssignmentMapper medalAssignmentMapper;

    @Autowired
    private MedalMapper medalMapper;

    @Autowired
    private PartnerRelationMapper partnerRelationMapper;

    @Autowired
    private TodoMapper todoMapper;

    @Autowired
    private ReservationMapper reservationMapper;

    @Autowired
    private SeatMapper seatMapper;

    @Autowired
    private StudyRoomMapper studyRoomMapper;

    @Autowired
    private PomodoroMapper pomodoroMapper;

    @Autowired
    private CalendarService calendarService;

    @Autowired
    private PointsRankingMapper pointsRankingMapper;

    /**
     * 获取当前登录用户的personId
     */
    private String getCurrentPersonId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof String) {
            return (String) principal;
        }
        throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "未授权：用户未登录");
    }

    /**
     * 3.0 首页
     */
    @Override
    public HomeResponse getHome() {
        String personId = getCurrentPersonId();
        User user = userMapper.selectByPersonId(personId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "用户不存在");
        }

        HomeResponse response = new HomeResponse();
        
        // 设置每日名言（这里使用固定的名言，实际可以从数据库或API获取）
        response.setQuote("成功不是将来才有的，而是从决定去做的那一刻起，持续累积而成。");
        response.setAuthor("俞敏洪");
        response.setRealName(user.getRealName());

        // 计算今日学习时长和番茄钟数量
        LocalDate today = LocalDate.now();
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime todayEnd = today.plusDays(1).atStartOfDay();

        // 查询今日已完成的番茄钟
        List<Pomodoro> todayPomodoros = pomodoroMapper.selectList(
            new LambdaQueryWrapper<Pomodoro>()
                .eq(Pomodoro::getPersonId, personId)
                .ge(Pomodoro::getStartTime, todayStart)
                .lt(Pomodoro::getStartTime, todayEnd)
                .isNotNull(Pomodoro::getCloseTime)
        );
        
        int todayPomodoroCount = todayPomodoros.size();
        double todayStudyTime = todayPomodoros.stream()
            .mapToDouble(p -> p.getDuration() / 60.0)
            .sum();

        response.setTodayStudyTime(todayStudyTime);
        response.setTodayPomodoro(todayPomodoroCount);
        
        // 连续学习天数与查询打卡日历接口保持一致，调用日历服务获取
        response.setConsecutiveDays(calendarService.getCalendar().getConsecutiveDays());

        // 查询学习伙伴列表
        List<PartnerRelation> partners = partnerRelationMapper.selectList(
            new LambdaQueryWrapper<PartnerRelation>()
                .eq(PartnerRelation::getPersonId, personId)
        );

        List<HomeResponse.PartnerInfo> partnerList = partners.stream().map(partner -> {
            HomeResponse.PartnerInfo info = new HomeResponse.PartnerInfo();
            info.setPartnerId(partner.getId());
            info.setPartnerPersonId(partner.getPartnerPersonId());
            
            // 获取伙伴信息
            User partnerUser = userMapper.selectByPersonId(partner.getPartnerPersonId());
            if (partnerUser != null) {
                info.setRealName(partnerUser.getRealName());
            }
            
            // 获取伙伴当前最高优先级待办
            Todo topTodo = todoMapper.selectOne(
                new LambdaQueryWrapper<Todo>()
                    .eq(Todo::getPersonId, partner.getPartnerPersonId())
                    .eq(Todo::getStatus, "IN_PROGRESS")
                    .orderByDesc(Todo::getPriority)
                    .last("LIMIT 1")
            );
            info.setTopPriority(topTodo != null ? topTodo.getTitle() : null);
            
            // 获取伙伴当前座位信息
            Reservation currentReservation = reservationMapper.selectOne(
                new LambdaQueryWrapper<Reservation>()
                    .eq(Reservation::getPersonId, partner.getPartnerPersonId())
                    .eq(Reservation::getStatus, "进行中")
                    .le(Reservation::getReserveDate, LocalDate.now())
                    .orderByDesc(Reservation::getCreateTime)
                    .last("LIMIT 1")
            );
            
            if (currentReservation != null) {
                Seat seat = seatMapper.selectById(currentReservation.getSeatId());
                if (seat != null) {
                    info.setSeatCode(seat.getSeatCode());
                    StudyRoom room = studyRoomMapper.selectById(seat.getRoomId());
                    if (room != null) {
                        info.setRoomName(room.getRoomName());
                    }
                }
            }
            
            info.setCreateTime(partner.getCreateTime());
            return info;
        }).collect(Collectors.toList());

        response.setPartnerList(partnerList);
        return response;
    }

    /**
     * 3.1 获取用户个人信息
     */
    @Override
    public UserInfoResponse getUserInfo() {
        String personId = getCurrentPersonId();
        User user = userMapper.selectByPersonId(personId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "用户不存在");
        }

        UserInfoResponse response = new UserInfoResponse();
        response.setUserId(user.getId());
        response.setPersonId(user.getPersonId());
        response.setRealName(user.getRealName());
        response.setAvatar(user.getAvatar());
        response.setPhone(user.getPhone());
        response.setRole(user.getRole());
        response.setCreditScore(user.getCreditScore());
        response.setRegisterTime(user.getRegisterTime());

        // 设置偏好
        UserInfoResponse.Preference preference = new UserInfoResponse.Preference();
        preference.setRoomTypes(parseJsonArray(user.getRoomTypes()));
        preference.setSeatFeatures(parseJsonArray(user.getSeatFeatures()));
        preference.setAvoidPeakHours(user.getAvoidPeakHours() != null && user.getAvoidPeakHours() == 1);
        preference.setMaxReserveDuration(user.getMaxReserveDuration());
        response.setPreference(preference);

        // 计算注册天数
        if (user.getRegisterTime() != null) {
            long days = ChronoUnit.DAYS.between(user.getRegisterTime().toLocalDate(), LocalDate.now());
            response.setDaysSinceRegistration((int) days);
        }

        response.setSeasonName(user.getSeasonName());
        response.setPersonalPoints(user.getPersonalPoints());
        
        // 计算排名：优先使用排行榜快照中的rank，缺失时按积分降序动态估算
        Integer rank = calculateUserRank(personId, user.getSeasonName(), user.getPersonalPoints());
        response.setRank(rank);
        
        // 计算总学习天数：从预约签退记录和番茄钟记录中统计不重复的学习日期
        Set<String> studyDates = new HashSet<>();
        
        // 从预约签退记录中获取学习日期
        List<Reservation> reservations = reservationMapper.selectList(
            new LambdaQueryWrapper<Reservation>()
                .eq(Reservation::getPersonId, personId)
                .isNotNull(Reservation::getCheckOutTime)
        );
        for (Reservation r : reservations) {
            if (r.getCheckOutTime() != null) {
                studyDates.add(r.getCheckOutTime().toLocalDate().toString());
            }
        }
        
        // 从番茄钟记录中获取学习日期
        List<Pomodoro> pomodoros = pomodoroMapper.selectList(
            new LambdaQueryWrapper<Pomodoro>()
                .eq(Pomodoro::getPersonId, personId)
                .isNotNull(Pomodoro::getCloseTime)
        );
        for (Pomodoro p : pomodoros) {
            if (p.getCloseTime() != null) {
                studyDates.add(p.getCloseTime().toLocalDate().toString());
            }
        }
        
        response.setTotalStudyDays(studyDates.size());

        // 查询勋章列表
        List<MedalAssignment> assignments = medalAssignmentMapper.selectList(
            new LambdaQueryWrapper<MedalAssignment>()
                .eq(MedalAssignment::getPersonId, personId)
                .orderByDesc(MedalAssignment::getAssignTime)
        );

        List<UserInfoResponse.MedalInfo> medalList = assignments.stream().map(assignment -> {
            Medal medal = medalMapper.selectById(assignment.getMedalId());
            if (medal != null) {
                UserInfoResponse.MedalInfo medalInfo = new UserInfoResponse.MedalInfo();
                medalInfo.setMedalId(medal.getId());
                medalInfo.setMedalName(medal.getMedalName());
                medalInfo.setDescription(medal.getDescription());
                medalInfo.setIconUrl(medal.getIconUrl());
                medalInfo.setAssignTime(assignment.getAssignTime());
                return medalInfo;
            }
            return null;
        }).filter(Objects::nonNull).collect(Collectors.toList());

        response.setMedalList(medalList);
        return response;
    }

    /**
     * 3.6 上传头像：保存到本地 uploads 目录并更新用户头像URL
     */
    @Value("${xueyu.upload-dir:./uploads}")
    private String uploadDir;

    @Override
    @Transactional
    public String updateAvatar(MultipartFile file) {
        String personId = getCurrentPersonId();
        User user = userMapper.selectByPersonId(personId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "用户不存在");
        }
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.INVALID_PARAM.getCode(), "头像文件不能为空");
        }

        // 校验文件类型（仅允许常见图片格式）
        String originalName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String ext = originalName.contains(".")
                ? originalName.substring(originalName.lastIndexOf('.')).toLowerCase()
                : "";
        if (!List.of(".jpg", ".jpeg", ".png", ".gif", ".webp").contains(ext)) {
            throw new BusinessException(ResultCode.INVALID_PARAM.getCode(), "仅支持 jpg/jpeg/png/gif/webp 格式的图片");
        }
        // 限制 5MB
        if (file.getSize() > 5 * 1024 * 1024) {
            throw new BusinessException(ResultCode.INVALID_PARAM.getCode(), "头像文件不能超过5MB");
        }

        try {
            java.io.File dir = new java.io.File(uploadDir);
            if (!dir.exists() && !dir.mkdirs()) {
                throw new BusinessException(ResultCode.SYSTEM_ERROR.getCode(), "头像目录创建失败");
            }
            String filename = "avatar_" + personId + "_" + System.currentTimeMillis() + ext;
            file.transferTo(new java.io.File(dir, filename).getAbsoluteFile());

            String url = "/api/uploads/" + filename;
            user.setAvatar(url);
            userMapper.updateById(user);
            return url;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ResultCode.SYSTEM_ERROR.getCode(), "头像保存失败，请稍后重试");
        }
    }

    /**
     * 解析JSON数组字符串为List
     */
    private List<String> parseJsonArray(String jsonArray) {
        if (jsonArray == null || jsonArray.isEmpty()) {
            return new ArrayList<>();
        }
        // 简单解析，实际应该使用JSON库
        String cleaned = jsonArray.replaceAll("[\"\\[\\]]", "").trim();
        if (cleaned.isEmpty()) {
            return new ArrayList<>();
        }
        return Arrays.asList(cleaned.split(",\\s*"));
    }

    /**
     * 3.2 修改用户个人信息（仅手机号）
     */
    @Override
    @Transactional
    public void updateUserInfo(UserInfoUpdateRequest request) {
        String personId = getCurrentPersonId();
        User user = userMapper.selectByPersonId(personId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "用户不存在");
        }

        // 检查手机号是否已被其他用户使用
        User existingUser = userMapper.selectByPhone(request.getPhone());
        if (existingUser != null && !existingUser.getPersonId().equals(personId)) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR.getCode(), "手机号已被其他用户使用");
        }

        // 更新手机号
        user.setPhone(request.getPhone());
        userMapper.updateById(user);
    }

    /**
     * 3.3 修改登录密码
     */
    @Override
    @Transactional
    public void updatePassword(UserPasswordUpdateRequest request) {
        String personId = getCurrentPersonId();
        User user = userMapper.selectByPersonId(personId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "用户不存在");
        }

        // 验证旧密码
        BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR.getCode(), "旧密码错误");
        }

        // 验证新密码和确认密码是否一致
        if (!request.getNewPassword().equals(request.getConfirmNewPassword())) {
            throw new BusinessException(ResultCode.BUSINESS_ERROR.getCode(), "新密码和确认密码不一致");
        }

        // 更新密码
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userMapper.updateById(user);
    }

    /**
     * 3.4 查询信用分明细
     */
    @Override
    public PageResult<UserCreditResponse> getCreditList(Integer pageNum, Integer pageSize) {
        String personId = getCurrentPersonId();

        // 分页查询信用分记录
        Page<CreditRecord> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<CreditRecord> queryWrapper = new LambdaQueryWrapper<CreditRecord>()
            .eq(CreditRecord::getPersonId, personId)
            .orderByDesc(CreditRecord::getCreateTime);
        
        Page<CreditRecord> creditPage = creditRecordMapper.selectPage(page, queryWrapper);

        // 转换为响应对象
        List<UserCreditResponse> responseList = creditPage.getRecords().stream().map(record -> {
            UserCreditResponse response = new UserCreditResponse();
            response.setCreditRecordId(record.getId());
            response.setChangeType(record.getChangeType());
            response.setChangeScore(record.getChangeScore());
            response.setCurrentScore(record.getCurrentScore());
            response.setReason(record.getReason());
            response.setCreateTime(record.getCreateTime());
            response.setCanAppeal(record.getCanAppeal() != null && record.getCanAppeal() == 1);
            return response;
        }).collect(Collectors.toList());

        return new PageResult<>(
            creditPage.getTotal(),
            (int) creditPage.getPages(),
            (int) creditPage.getCurrent(),
            (int) creditPage.getSize(),
            responseList
        );
    }

    /**
     * 3.5 设置预约偏好
     */
    @Override
    @Transactional
    public void updatePreference(UserPreferenceRequest request) {
        String personId = getCurrentPersonId();
        User user = userMapper.selectByPersonId(personId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "用户不存在");
        }

        // 更新偏好设置
        if (request.getRoomTypes() != null) {
            user.setRoomTypes(formatJsonArray(request.getRoomTypes()));
        }
        if (request.getSeatFeatures() != null) {
            user.setSeatFeatures(formatJsonArray(request.getSeatFeatures()));
        }
        if (request.getAvoidPeakHours() != null) {
            user.setAvoidPeakHours(request.getAvoidPeakHours() ? 1 : 0);
        }
        if (request.getMaxReserveDuration() != null) {
            user.setMaxReserveDuration(request.getMaxReserveDuration());
        }

        userMapper.updateById(user);
    }

    /**
     * 将List格式化为JSON数组字符串
     */
    private String formatJsonArray(List<String> list) {
        if (list == null || list.isEmpty()) {
            return "[]";
        }
        return "[\"" + String.join("\", \"", list) + "\"]";
    }

    /**
     * 计算用户排名
     * @param personId 用户ID
     * @param seasonName 赛季名称
     * @param personalPoints 个人积分
     * @return 排名
     */
    private Integer calculateUserRank(String personId, String seasonName, Integer personalPoints) {
        if (seasonName == null || seasonName.isEmpty()) {
            return 0;
        }

        int points = personalPoints == null ? 0 : personalPoints;

        // 优先使用排行榜快照中的rank
        PointsRanking myRanking = pointsRankingMapper.selectOne(
            new LambdaQueryWrapper<PointsRanking>()
                .eq(PointsRanking::getSeasonName, seasonName)
                .eq(PointsRanking::getPersonId, personId)
                .last("LIMIT 1")
        );

        if (myRanking != null && myRanking.getRank() != null) {
            return myRanking.getRank();
        }

        // 如果快照中没有，动态计算排名
        Long higherCount = pointsRankingMapper.selectCount(
            new LambdaQueryWrapper<PointsRanking>()
                .eq(PointsRanking::getSeasonName, seasonName)
                .gt(PointsRanking::getPoints, points)
        );

        return (higherCount == null ? 0 : higherCount.intValue()) + 1;
    }
}
