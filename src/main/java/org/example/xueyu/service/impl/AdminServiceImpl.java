package org.example.xueyu.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.common.result.ResultCode;
import org.example.xueyu.mapper.AnnouncementMapper;
import org.example.xueyu.mapper.AdminAuditLogMapper;
import org.example.xueyu.mapper.PartnerPointsRankingMapper;
import org.example.xueyu.mapper.PointsRankingMapper;
import org.example.xueyu.mapper.MedalAssignmentMapper;
import org.example.xueyu.mapper.MedalMapper;
import org.example.xueyu.mapper.ReservationMapper;
import org.example.xueyu.mapper.SeatMapper;
import org.example.xueyu.mapper.StudyRoomMapper;
import org.example.xueyu.mapper.UserMapper;
import org.example.xueyu.model.dto.request.admin.AdminMedalRequest;
import org.example.xueyu.model.dto.request.admin.AnnouncementCreateRequest;
import org.example.xueyu.model.dto.request.admin.CreditUpdateRequest;
import org.example.xueyu.model.dto.request.admin.SeasonUpdateRequest;
import org.example.xueyu.model.dto.response.admin.*;
import org.example.xueyu.model.entity.Announcement;
import org.example.xueyu.model.entity.AdminAuditLog;
import org.example.xueyu.model.entity.PartnerPointsRanking;
import org.example.xueyu.model.entity.PointsRanking;
import org.example.xueyu.model.entity.Medal;
import org.example.xueyu.model.entity.MedalAssignment;
import org.example.xueyu.model.entity.Reservation;
import org.example.xueyu.model.entity.Seat;
import org.example.xueyu.model.entity.StudyRoom;
import org.example.xueyu.model.entity.User;
import org.example.xueyu.service.AdminService;
import org.example.xueyu.service.CreditService;
import org.example.xueyu.service.NotificationService;
import org.example.xueyu.service.PointsService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AdminServiceImpl implements AdminService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private AnnouncementMapper announcementMapper;

    @Autowired
    private PointsRankingMapper pointsRankingMapper;

    @Autowired
    private PartnerPointsRankingMapper partnerPointsRankingMapper;

    @Autowired
    private MedalMapper medalMapper;

    @Autowired
    private MedalAssignmentMapper medalAssignmentMapper;

    @Autowired
    private ReservationMapper reservationMapper;

    @Autowired
    private SeatMapper seatMapper;

    @Autowired
    private StudyRoomMapper studyRoomMapper;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private PointsService pointsService;

    @Autowired
    private CreditService creditService;

    @Autowired
    private AdminAuditLogMapper adminAuditLogMapper;

    private String getCurrentPersonId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof String personId && !personId.isBlank()) {
            return personId;
        }
        throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "未授权：用户未登录");
    }

    private void checkAdminPermission() {
        String currentPersonId = getCurrentPersonId();
        User currentUser = userMapper.selectByPersonId(currentPersonId);
        if (currentUser == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "用户不存在");
        }
        String role = currentUser.getRole();
        if (!"管理员".equals(role) && !"超级管理员".equals(role)) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "权限不足：仅管理员可操作");
        }
    }

    private void checkSuperAdminPermission() {
        String currentPersonId = getCurrentPersonId();
        User currentUser = userMapper.selectByPersonId(currentPersonId);
        if (currentUser == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "用户不存在");
        }
        if (!"超级管理员".equals(currentUser.getRole())) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "权限不足：仅超级管理员可操作");
        }
    }

    @Override
    @Transactional
    public CreditUpdateResponse updateCredit(CreditUpdateRequest request) {
        checkAdminPermission();

        if (request.getChangeScore() == null || request.getChangeScore() == 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "变更分数不能为0");
        }

        if (userMapper.selectByPersonId(request.getPersonId()) == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "目标用户不存在");
        }

        CreditService.CreditChange change = creditService.changeCredit(
                request.getPersonId(),
                request.getChangeScore(),
                request.getReason(),
                request.getChangeScore() < 0);
        if (change.record() != null) {
            notificationService.create(request.getPersonId(), "CREDIT", "信用分变更",
                    request.getReason() + "，信用分 " + (change.actualDelta() > 0 ? "+" : "")
                            + change.actualDelta() + "，当前 " + change.newScore() + " 分",
                    change.record().getId(),
                    "CREDIT_RECORD:" + change.record().getId() + ":" + request.getPersonId());
        }
        audit("CREDIT_UPDATE", "USER", request.getPersonId(),
                "修改信用分 " + change.actualDelta() + "，原因: " + request.getReason());

        CreditUpdateResponse response = new CreditUpdateResponse();
        response.setNewCreditScore(change.newScore());
        response.setUpdateTime(LocalDateTime.now());
        return response;
    }

    @Override
    public PageResult<AdminReserveInfoResponse> getReserveList(String status, String reserveDate, Integer pageNum, Integer pageSize) {
        checkAdminPermission();

        int safePageNum = (pageNum == null || pageNum < 1) ? 1 : pageNum;
        int safePageSize = (pageSize == null || pageSize < 1) ? 10 : pageSize;

        LambdaQueryWrapper<Reservation> queryWrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            queryWrapper.eq(Reservation::getStatus, status);
        }
        if (reserveDate != null && !reserveDate.isBlank()) {
            LocalDate parsedDate;
            try {
                parsedDate = LocalDate.parse(reserveDate, DateTimeFormatter.ISO_LOCAL_DATE);
            } catch (Exception e) {
                throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "reserveDate格式错误，应为YYYY-MM-DD");
            }
            queryWrapper.eq(Reservation::getReserveDate, parsedDate);
        }
        queryWrapper.orderByDesc(Reservation::getCreateTime);

        Page<Reservation> page = new Page<>(safePageNum, safePageSize);
        Page<Reservation> resultPage = reservationMapper.selectPage(page, queryWrapper);
        List<Reservation> reservations = resultPage.getRecords();

        if (reservations == null || reservations.isEmpty()) {
            return PageResult.of(resultPage.getTotal(), safePageNum, safePageSize, Collections.emptyList());
        }

        List<String> personIds = reservations.stream()
                .map(Reservation::getPersonId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        Map<String, User> userMap = personIds.isEmpty()
                ? Collections.emptyMap()
                : userMapper.selectList(new LambdaQueryWrapper<User>().in(User::getPersonId, personIds))
                .stream().collect(Collectors.toMap(User::getPersonId, Function.identity(), (a, b) -> a));

        List<Integer> seatIds = reservations.stream()
                .map(Reservation::getSeatId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        Map<Integer, Seat> seatMap = seatIds.isEmpty()
                ? Collections.emptyMap()
                : seatMapper.selectBatchIds(seatIds).stream()
                .collect(Collectors.toMap(Seat::getId, Function.identity(), (a, b) -> a));

        List<Integer> roomIds = seatMap.values().stream()
                .map(Seat::getRoomId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        Map<Integer, StudyRoom> roomMap = roomIds.isEmpty()
                ? Collections.emptyMap()
                : studyRoomMapper.selectBatchIds(roomIds).stream()
                .collect(Collectors.toMap(StudyRoom::getId, Function.identity(), (a, b) -> a));

        List<AdminReserveInfoResponse> list = reservations.stream().map(r -> {
            AdminReserveInfoResponse item = new AdminReserveInfoResponse();
            item.setReserveId(r.getId());
            item.setPersonId(r.getPersonId());
            item.setSeatId(r.getSeatId());
            item.setReserveDate(r.getReserveDate());
            item.setStartTime(r.getStartTime() == null ? null : r.getStartTime().format(DateTimeFormatter.ofPattern("HH:mm")));
            item.setEndTime(r.getEndTime() == null ? null : r.getEndTime().format(DateTimeFormatter.ofPattern("HH:mm")));
            item.setStatus(r.getStatus());
            item.setCreateTime(r.getCreateTime());

            User u = userMap.get(r.getPersonId());
            item.setRealName(u == null ? "" : u.getRealName());

            Seat seat = seatMap.get(r.getSeatId());
            if (seat != null) {
                StudyRoom room = roomMap.get(seat.getRoomId());
                item.setRoomName(room == null ? "" : room.getRoomName());
            } else {
                item.setRoomName("");
            }
            return item;
        }).collect(Collectors.toList());

        return PageResult.of(resultPage.getTotal(), safePageNum, safePageSize, list);
    }

    @Override
    public AnnouncementCreateResponse createAnnouncement(AnnouncementCreateRequest request) {
        checkAdminPermission();

        if (request.getPublishTime() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "发布时间不能为空");
        }
        if (!request.getPublishTime().isAfter(LocalDateTime.now())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "发布时间必须晚于当前时间");
        }

        Announcement announcement = new Announcement();
        announcement.setTitle(request.getTitle());
        announcement.setContent(request.getContent());
        announcement.setPublishTime(request.getPublishTime());
        announcement.setCreateTime(LocalDateTime.now());
        announcementMapper.insert(announcement);

        AnnouncementCreateResponse response = new AnnouncementCreateResponse();
        response.setAnnouncementId(announcement.getId());
        response.setCreateTime(announcement.getCreateTime());

        //通过WebSocket通知所有在线用户有新公告发布
        Map map = new HashMap<>();
        map.put("type", "AdminAnnouncement");
        map.put("title", "管理员发布了新通告：" + request.getTitle());
        map.put("time", response.getCreateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));

        try {
            String payload = objectMapper.writeValueAsString(map);
            WebSocketServer.sendMessageToAll(payload);
        } catch (JsonProcessingException e) {
            // 序列化失败则使用 map 的 toString 作为兜底，保证消息仍可发送
            WebSocketServer.sendMessageToAll(map.toString());
        }
        return response;
    }

    @Override
    @Transactional
    public SeasonUpdateResponse updateSeason(SeasonUpdateRequest request) {
        checkSuperAdminPermission();

        String newSeasonName = request.getSeasonName();
        boolean resetPoints = Boolean.TRUE.equals(request.getResetPoints());
        List<User> users = userMapper.selectAllForUpdate();

        // 赛季重置前，为有积分的用户写入「赛季重置」流水
        if (resetPoints) {
            for (User u : users) {
                String oldSeasonName = u.getSeasonName() == null ? "2024春季赛季" : u.getSeasonName();
                pointsService.resetPoints(
                        u.getPersonId(),
                        "赛季重置清零",
                        "SEASON_RESET:" + oldSeasonName + ":" + newSeasonName + ":" + u.getPersonId());
            }
        }

        // 统计用户总数，用于返回 resetCount
        int resetCount = users.size();

        LambdaUpdateWrapper<User> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.set(User::getSeasonName, newSeasonName);
        userMapper.update(null, updateWrapper);

        // 切换赛季时清空排行榜快照，避免读取到旧赛季数据
        pointsRankingMapper.delete(new LambdaQueryWrapper<PointsRanking>());
        partnerPointsRankingMapper.delete(new LambdaQueryWrapper<PartnerPointsRanking>());

        audit("SEASON_UPDATE", "SEASON", newSeasonName,
                resetPoints ? "切换赛季并重置全部用户积分" : "切换赛季（保留积分）");

        SeasonUpdateResponse response = new SeasonUpdateResponse();
        response.setNewSeasonName(newSeasonName);
        response.setResetCount(resetPoints ? resetCount : 0);
        return response;
    }

    @Override
    @Transactional
    public AdminMedalResponse sendMedal(AdminMedalRequest request) {
        checkAdminPermission();

        User targetUser = userMapper.selectByPersonId(request.getPersonId());
        if (targetUser == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "目标用户不存在");
        }

        Medal medal = medalMapper.selectById(request.getMedalId());
        if (medal == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "勋章不存在");
        }

        MedalAssignment existing = medalAssignmentMapper.selectOne(
                new LambdaQueryWrapper<MedalAssignment>()
                        .eq(MedalAssignment::getPersonId, request.getPersonId())
                        .eq(MedalAssignment::getMedalId, request.getMedalId())
                        .last("LIMIT 1")
        );
        if (existing != null) {
            throw new BusinessException(ResultCode.CONFLICT.getCode(), "该用户已拥有该勋章，无需重复发放");
        }

        MedalAssignment assignment = new MedalAssignment();
        assignment.setPersonId(request.getPersonId());
        assignment.setMedalId(request.getMedalId());
        assignment.setAssignTime(LocalDateTime.now());
        medalAssignmentMapper.insert(assignment);

        AdminMedalResponse response = new AdminMedalResponse();
        response.setMedalAssignId(assignment.getId());
        response.setMedalName(medal.getMedalName());
        response.setAssignTime(assignment.getAssignTime());

        // 站内通知 + 审计日志
        notificationService.create(request.getPersonId(), "MEDAL", "获得新勋章",
                "恭喜获得勋章「" + medal.getMedalName() + "」", assignment.getId(),
                "MEDAL_ASSIGNMENT:" + assignment.getId() + ":" + request.getPersonId());
        audit("MEDAL_SEND", "USER", request.getPersonId(), "发放勋章: " + medal.getMedalName());
        return response;
    }

    /**
     * 记录管理员操作审计日志（失败不影响主流程）
     */
    private void audit(String action, String targetType, String targetId, String detail) {
        try {
            String operatorPersonId = getCurrentPersonId();
            User operator = userMapper.selectByPersonId(operatorPersonId);

            AdminAuditLog log = new AdminAuditLog();
            log.setOperatorPersonId(operatorPersonId);
            log.setOperatorName(operator == null ? "" : operator.getRealName());
            log.setAction(action);
            log.setTargetType(targetType);
            log.setTargetId(targetId);
            log.setDetail(detail);
            adminAuditLogMapper.insert(log);
        } catch (Exception ignored) {
        }
    }
}
