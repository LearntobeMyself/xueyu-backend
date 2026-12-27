package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.common.result.ResultCode;
import org.example.xueyu.mapper.*;
import org.example.xueyu.model.dto.request.admin.*;
import org.example.xueyu.model.dto.response.admin.*;
import org.example.xueyu.model.entity.*;
import org.example.xueyu.service.AdminOpsService;
import org.example.xueyu.service.CreditService;
import org.example.xueyu.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AdminOpsServiceImpl implements AdminOpsService {

    /** 爽约扣除信用分 */
    private static final int NO_SHOW_CREDIT_DEDUCTION = 5;

    /** 预约状态（数据库中文值）与前端 admin 枚举映射 */
    private static final Map<String, String> STATUS_TO_ENUM = Map.of(
            "未开始", "pending",
            "进行中", "in_use",
            "已结束", "completed",
            "已取消", "cancelled",
            "已爽约", "no_show"
    );
    private static final Map<String, String> ENUM_TO_STATUS = STATUS_TO_ENUM.entrySet().stream()
            .collect(Collectors.toMap(Map.Entry::getValue, Map.Entry::getKey));

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private StudyRoomMapper studyRoomMapper;

    @Autowired
    private SeatMapper seatMapper;

    @Autowired
    private ReservationMapper reservationMapper;

    @Autowired
    private CreditRecordMapper creditRecordMapper;

    @Autowired
    private AnnouncementMapper announcementMapper;

    @Autowired
    private AdminAuditLogMapper adminAuditLogMapper;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private CreditService creditService;

    private String getCurrentPersonId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof String personId && !personId.isBlank()) {
            return personId;
        }
        throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "未授权：用户未登录");
    }

    // ==================== 仪表盘 / 统计 ====================

    @Override
    public AdminDashboardResponse getDashboard() {
        AdminDashboardResponse response = new AdminDashboardResponse();

        response.setTotalUsers(userMapper.selectCount(null));
        response.setTotalRooms(studyRoomMapper.selectCount(null));
        response.setOpenRooms(studyRoomMapper.selectCount(
                new LambdaQueryWrapper<StudyRoom>().eq(StudyRoom::getStatus, 1)));
        response.setTotalSeats(seatMapper.selectCount(null));
        response.setAvailableSeats(seatMapper.selectCount(
                new LambdaQueryWrapper<Seat>().eq(Seat::getStatus, 1)));

        LocalDate today = LocalDate.now();
        response.setTodayReservations(reservationMapper.selectCount(
                new LambdaQueryWrapper<Reservation>().eq(Reservation::getReserveDate, today)));
        response.setPendingReservations(reservationMapper.selectCount(
                new LambdaQueryWrapper<Reservation>()
                        .eq(Reservation::getReserveDate, today)
                        .eq(Reservation::getStatus, "未开始")));
        response.setInUseReservations(reservationMapper.selectCount(
                new LambdaQueryWrapper<Reservation>()
                        .eq(Reservation::getReserveDate, today)
                        .eq(Reservation::getStatus, "进行中")));
        response.setCompletedReservations(reservationMapper.selectCount(
                new LambdaQueryWrapper<Reservation>().eq(Reservation::getStatus, "已结束")));
        response.setCancelledReservations(reservationMapper.selectCount(
                new LambdaQueryWrapper<Reservation>().eq(Reservation::getStatus, "已取消")));
        response.setNoShowReservations(reservationMapper.selectCount(
                new LambdaQueryWrapper<Reservation>().eq(Reservation::getStatus, "已爽约")));

        // 平均信用分（聚合下推到数据库）
        QueryWrapper<User> avgWrapper = new QueryWrapper<>();
        avgWrapper.select("IFNULL(AVG(credit_score), 0) AS avg_score");
        List<Map<String, Object>> maps = userMapper.selectMaps(avgWrapper);
        double avg = 0;
        if (maps != null && !maps.isEmpty() && maps.get(0).get("avg_score") != null) {
            avg = ((Number) maps.get(0).get("avg_score")).doubleValue();
        }
        response.setAvgCreditScore(BigDecimal.valueOf(avg).setScale(1, RoundingMode.HALF_UP));
        return response;
    }

    @Override
    public List<AdminStatisticsItem> getStatistics(String range) {
        int days = "30d".equalsIgnoreCase(range) ? 30 : 7;
        LocalDate today = LocalDate.now();
        LocalDate from = today.minusDays(days - 1L);

        List<Reservation> reservations = reservationMapper.selectList(
                new LambdaQueryWrapper<Reservation>()
                        .ge(Reservation::getReserveDate, from)
                        .le(Reservation::getReserveDate, today));

        // 按日期聚合
        Map<LocalDate, List<Reservation>> byDate = reservations.stream()
                .filter(r -> r.getReserveDate() != null)
                .collect(Collectors.groupingBy(Reservation::getReserveDate));

        List<AdminStatisticsItem> result = new ArrayList<>(days);
        for (int i = 0; i < days; i++) {
            LocalDate date = from.plusDays(i);
            List<Reservation> dayList = byDate.getOrDefault(date, List.of());

            AdminStatisticsItem item = new AdminStatisticsItem();
            item.setDate(date);
            item.setReservations((long) dayList.size());
            item.setCheckIns(dayList.stream().filter(r -> r.getCheckInTime() != null).count());
            item.setNoShows(dayList.stream()
                    .filter(r -> "已爽约".equals(r.getStatus())).count());

            double hours = dayList.stream()
                    .filter(r -> r.getCheckInTime() != null && r.getCheckOutTime() != null)
                    .mapToDouble(r -> Duration.between(
                            r.getCheckInTime(), r.getCheckOutTime()).getSeconds() / 3600.0)
                    .sum();
            item.setStudyHours(BigDecimal.valueOf(hours).setScale(1, RoundingMode.HALF_UP));
            result.add(item);
        }
        return result;
    }

    // ==================== 用户管理 ====================

    @Override
    public PageResult<AdminUserResponse> getUserList(Integer pageNum, Integer pageSize, String keyword) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .orderByDesc(User::getRegisterTime);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(User::getRealName, keyword).or().like(User::getPersonId, keyword));
        }

        Page<User> page = userMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<AdminUserResponse> responseList = page.getRecords().stream()
                .map(this::toAdminUserResponse)
                .collect(Collectors.toList());

        return new PageResult<>(
                page.getTotal(),
                (int) page.getPages(),
                (int) page.getCurrent(),
                (int) page.getSize(),
                responseList
        );
    }

    @Override
    public AdminUserResponse getUserDetail(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "用户不存在");
        }
        return toAdminUserResponse(user);
    }

    @Override
    public PageResult<CreditRecord> getUserCreditRecords(Long userId, Integer pageNum, Integer pageSize) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "用户不存在");
        }

        Page<CreditRecord> page = creditRecordMapper.selectPage(
                new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<CreditRecord>()
                        .eq(CreditRecord::getPersonId, user.getPersonId())
                        .orderByDesc(CreditRecord::getCreateTime));

        return new PageResult<>(
                page.getTotal(),
                (int) page.getPages(),
                (int) page.getCurrent(),
                (int) page.getSize(),
                page.getRecords()
        );
    }

    private AdminUserResponse toAdminUserResponse(User user) {
        AdminUserResponse response = new AdminUserResponse();
        response.setUserId(user.getId());
        response.setPersonId(user.getPersonId());
        response.setRealName(user.getRealName());
        response.setPhone(user.getPhone());
        response.setRole(user.getRole());
        response.setCreditScore(user.getCreditScore());
        response.setRegisterTime(user.getRegisterTime());
        response.setTotalStudyTime(user.getTotalStudyTime());
        response.setTotalPomodoro(user.getTotalPomodoro());
        response.setPersonalPoints(user.getPersonalPoints());
        response.setSeasonName(user.getSeasonName());
        return response;
    }

    // ==================== 自习室管理 ====================

    @Override
    public List<AdminRoomResponse> getRooms() {
        List<StudyRoom> rooms = studyRoomMapper.selectList(
                new LambdaQueryWrapper<StudyRoom>().orderByAsc(StudyRoom::getId));
        return rooms.stream().map(this::toRoomResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public AdminRoomResponse createRoom(AdminRoomCreateRequest request) {
        StudyRoom room = new StudyRoom();
        room.setRoomName(request.getRoomName());
        room.setCampus(request.getCampus());
        room.setAddress(request.getAddress());
        room.setOpenTime(request.getOpenTime() == null || request.getOpenTime().isBlank()
                ? "08:00-22:00" : request.getOpenTime());
        room.setTotalSeats(request.getTotalSeats());
        room.setFreeSeats(request.getTotalSeats());
        room.setStatus(1);
        room.setRoomType(request.getRoomType());
        room.setDescription(request.getDescription());
        studyRoomMapper.insert(room);

        audit("ROOM_CREATE", "ROOM", String.valueOf(room.getId()),
                "新增自习室: " + request.getRoomName());
        return toRoomResponse(studyRoomMapper.selectById(room.getId()));
    }

    @Override
    @Transactional
    public AdminRoomResponse updateRoom(Integer roomId, AdminRoomUpdateRequest request) {
        StudyRoom room = requireRoom(roomId);

        if (request.getRoomName() != null) room.setRoomName(request.getRoomName());
        if (request.getCampus() != null) room.setCampus(request.getCampus());
        if (request.getAddress() != null) room.setAddress(request.getAddress());
        if (request.getOpenTime() != null) room.setOpenTime(request.getOpenTime());
        if (request.getRoomType() != null) room.setRoomType(request.getRoomType());
        if (request.getDescription() != null) room.setDescription(request.getDescription());
        if (request.getTotalSeats() != null && !request.getTotalSeats().equals(room.getTotalSeats())) {
            int delta = request.getTotalSeats() - room.getTotalSeats();
            int free = (room.getFreeSeats() == null ? 0 : room.getFreeSeats()) + delta;
            room.setTotalSeats(request.getTotalSeats());
            room.setFreeSeats(Math.max(0, Math.min(request.getTotalSeats(), free)));
        }
        studyRoomMapper.updateById(room);

        audit("ROOM_UPDATE", "ROOM", String.valueOf(roomId), "更新自习室信息");
        return toRoomResponse(room);
    }

    @Override
    @Transactional
    public AdminRoomResponse updateRoomStatus(Integer roomId, AdminRoomStatusRequest request) {
        StudyRoom room = requireRoom(roomId);
        room.setStatus(mapRoomStatusToDb(request.getStatus()));
        studyRoomMapper.updateById(room);

        audit("ROOM_STATUS", "ROOM", String.valueOf(roomId),
                "自习室状态变更为: " + request.getStatus());
        return toRoomResponse(room);
    }

    private StudyRoom requireRoom(Integer roomId) {
        StudyRoom room = studyRoomMapper.selectById(roomId);
        if (room == null) {
            throw new BusinessException(ResultCode.ROOM_NOT_FOUND.getCode(), "自习室不存在");
        }
        return room;
    }

    /** 数据库 status: 1=开放, 0=关闭, 2=维护 */
    private String mapRoomStatusToAdmin(Integer dbStatus) {
        if (dbStatus == null) return "closed";
        return switch (dbStatus) {
            case 1 -> "open";
            case 2 -> "maintenance";
            default -> "closed";
        };
    }

    private Integer mapRoomStatusToDb(String adminStatus) {
        return switch (adminStatus) {
            case "open" -> 1;
            case "maintenance" -> 2;
            default -> 0;
        };
    }

    private AdminRoomResponse toRoomResponse(StudyRoom room) {
        AdminRoomResponse response = new AdminRoomResponse();
        response.setRoomId(room.getId());
        response.setRoomName(room.getRoomName());
        response.setCampus(room.getCampus());
        response.setAddress(room.getAddress());
        response.setOpenTime(room.getOpenTime());
        response.setTotalSeats(room.getTotalSeats());
        response.setFreeSeats(room.getFreeSeats());
        response.setStatus(mapRoomStatusToAdmin(room.getStatus()));
        response.setRoomType(room.getRoomType());
        response.setDescription(room.getDescription());
        return response;
    }

    // ==================== 座位管理 ====================

    @Override
    public List<AdminSeatResponse> getSeats(Integer roomId) {
        LambdaQueryWrapper<Seat> wrapper = new LambdaQueryWrapper<Seat>()
                .orderByAsc(Seat::getRoomId)
                .orderByAsc(Seat::getId);
        if (roomId != null) {
            wrapper.eq(Seat::getRoomId, roomId);
        }
        List<Seat> seats = seatMapper.selectList(wrapper);
        if (seats.isEmpty()) {
            return List.of();
        }

        // 房间名称
        List<Integer> roomIds = seats.stream().map(Seat::getRoomId).distinct().collect(Collectors.toList());
        Map<Integer, String> roomNameMap = studyRoomMapper.selectBatchIds(roomIds).stream()
                .collect(Collectors.toMap(StudyRoom::getId, StudyRoom::getRoomName, (a, b) -> a));

        // 今日有效预约 -> booked/occupied
        Map<Integer, String> activeReservationMap = reservationMapper.selectList(
                        new LambdaQueryWrapper<Reservation>()
                                .eq(Reservation::getReserveDate, LocalDate.now())
                                .in(Reservation::getStatus, List.of("未开始", "进行中")))
                .stream()
                .collect(Collectors.toMap(Reservation::getSeatId, Reservation::getStatus, (a, b) -> a));

        return seats.stream().map(seat -> {
            AdminSeatResponse response = new AdminSeatResponse();
            response.setSeatId(seat.getId());
            response.setSeatCode(seat.getSeatCode());
            response.setRoomId(seat.getRoomId());
            response.setRoomName(roomNameMap.getOrDefault(seat.getRoomId(), ""));
            response.setSeatType(seat.getSeatType());
            response.setHasPower(seat.getHasPower() != null && seat.getHasPower() == 1);
            response.setHasWindow(seat.getHasWindow() != null && seat.getHasWindow() == 1);

            if (seat.getStatus() == null || seat.getStatus() == 0) {
                response.setStatus("paused");
            } else if ("进行中".equals(activeReservationMap.get(seat.getId()))) {
                response.setStatus("occupied");
            } else if (activeReservationMap.containsKey(seat.getId())) {
                response.setStatus("booked");
            } else {
                response.setStatus("available");
            }
            return response;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public AdminSeatResponse updateSeatStatus(Integer seatId, AdminSeatStatusRequest request) {
        Seat seat = seatMapper.selectById(seatId);
        if (seat == null) {
            throw new BusinessException(ResultCode.SEAT_NOT_FOUND.getCode(), "座位不存在");
        }
        seat.setStatus("available".equals(request.getStatus()) ? 1 : 0);
        seatMapper.updateById(seat);

        audit("SEAT_STATUS", "SEAT", String.valueOf(seatId),
                "座位状态变更为: " + request.getStatus());

        AdminSeatResponse response = new AdminSeatResponse();
        response.setSeatId(seat.getId());
        response.setSeatCode(seat.getSeatCode());
        response.setRoomId(seat.getRoomId());
        response.setSeatType(seat.getSeatType());
        response.setStatus("available".equals(request.getStatus()) ? "available" : "paused");
        response.setHasPower(seat.getHasPower() != null && seat.getHasPower() == 1);
        response.setHasWindow(seat.getHasWindow() != null && seat.getHasWindow() == 1);
        return response;
    }

    // ==================== 预约管理 ====================

    @Override
    public PageResult<AdminReservationResponse> getReservations(String status, String date, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<Reservation> wrapper = new LambdaQueryWrapper<Reservation>()
                .orderByDesc(Reservation::getCreateTime);

        if (status != null && !status.isBlank()) {
            // 同时兼容前端枚举（pending/in_use/...）与数据库中文值
            String dbStatus = ENUM_TO_STATUS.getOrDefault(status, status);
            wrapper.eq(Reservation::getStatus, dbStatus);
        }
        if (date != null && !date.isBlank()) {
            wrapper.eq(Reservation::getReserveDate, LocalDate.parse(date));
        }

        Page<Reservation> page = reservationMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<Reservation> records = page.getRecords();
        List<AdminReservationResponse> responseList;
        if (records.isEmpty()) {
            responseList = List.of();
        } else {
            // 批量补齐姓名 / 座位 / 房间
            Map<String, User> userMap = userMapper.selectList(
                            new LambdaQueryWrapper<User>().in(User::getPersonId,
                                    records.stream().map(Reservation::getPersonId).distinct().collect(Collectors.toList())))
                    .stream()
                    .collect(Collectors.toMap(User::getPersonId, Function.identity(), (a, b) -> a));

            List<Integer> seatIds = records.stream()
                    .map(Reservation::getSeatId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
            Map<Integer, Seat> seatMap = seatIds.isEmpty() ? Map.of()
                    : seatMapper.selectBatchIds(seatIds).stream()
                    .collect(Collectors.toMap(Seat::getId, Function.identity(), (a, b) -> a));

            List<Integer> roomIds = seatMap.values().stream()
                    .map(Seat::getRoomId).distinct().collect(Collectors.toList());
            Map<Integer, String> roomNameMap = roomIds.isEmpty() ? Map.of()
                    : studyRoomMapper.selectBatchIds(roomIds).stream()
                    .collect(Collectors.toMap(StudyRoom::getId, StudyRoom::getRoomName, (a, b) -> a));

            DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");
            responseList = records.stream().map(r -> {
                AdminReservationResponse response = new AdminReservationResponse();
                response.setReserveId(r.getId());
                response.setPersonId(r.getPersonId());
                response.setDate(r.getReserveDate());
                response.setStartTime(r.getStartTime() == null ? null : r.getStartTime().format(timeFormatter));
                response.setEndTime(r.getEndTime() == null ? null : r.getEndTime().format(timeFormatter));
                response.setStatus(STATUS_TO_ENUM.getOrDefault(r.getStatus(), r.getStatus()));
                response.setCreateTime(r.getCreateTime());

                User user = userMap.get(r.getPersonId());
                response.setUserName(user == null ? "" : user.getRealName());

                Seat seat = r.getSeatId() == null ? null : seatMap.get(r.getSeatId());
                if (seat != null) {
                    response.setSeatId(seat.getId());
                    response.setSeatNumber(seat.getSeatCode());
                    response.setRoomId(seat.getRoomId());
                    response.setRoomName(roomNameMap.getOrDefault(seat.getRoomId(), ""));
                }
                return response;
            }).collect(Collectors.toList());
        }

        return new PageResult<>(
                page.getTotal(),
                (int) page.getPages(),
                (int) page.getCurrent(),
                (int) page.getSize(),
                responseList
        );
    }

    @Override
    @Transactional
    public AdminReservationActionResponse cancelReservation(Long reserveId) {
        Reservation reservation = requireReservation(reserveId);

        if ("已取消".equals(reservation.getStatus())) {
            throw new BusinessException(ResultCode.BUSINESS_CONFLICT.getCode(), "该预约已取消");
        }
        if ("已结束".equals(reservation.getStatus())) {
            throw new BusinessException(ResultCode.INVALID_PARAM.getCode(), "已结束的预约不能取消");
        }

        reservation.setStatus("已取消");
        reservationMapper.updateById(reservation);

        audit("RESERVATION_CANCEL", "RESERVATION", String.valueOf(reserveId),
                "管理员取消预约: " + reservation.getPersonId());
        notificationService.create(reservation.getPersonId(), "SYSTEM",
                "预约已取消", "管理员已取消你的预约（ID: " + reserveId + "）", reserveId,
                "RESERVATION_CANCEL:" + reserveId + ":" + reservation.getPersonId());
        return new AdminReservationActionResponse(reserveId, "cancelled");
    }

    @Override
    @Transactional
    public AdminReservationActionResponse markNoShow(Long reserveId) {
        Reservation reservation = requireReservation(reserveId);

        if ("已爽约".equals(reservation.getStatus())) {
            throw new BusinessException(ResultCode.BUSINESS_CONFLICT.getCode(), "该预约已标记爽约");
        }
        if (!"未开始".equals(reservation.getStatus())) {
            throw new BusinessException(ResultCode.INVALID_PARAM.getCode(), "仅未开始的预约可标记爽约");
        }

        reservation.setStatus("已爽约");
        reservationMapper.updateById(reservation);

        // 爽约扣除信用分并写流水
        User user = userMapper.selectByPersonId(reservation.getPersonId());
        if (user != null) {
            CreditService.CreditChange change = creditService.changeCredit(
                    user.getPersonId(),
                    -NO_SHOW_CREDIT_DEDUCTION,
                    "预约爽约（预约ID: " + reserveId + "）",
                    true);
            if (change.record() != null) {
                notificationService.create(user.getPersonId(), "CREDIT",
                        "信用分变更", "预约爽约，信用分 " + change.actualDelta()
                                + "，当前 " + change.newScore() + " 分", reserveId,
                        "CREDIT_RECORD:" + change.record().getId() + ":" + user.getPersonId());
            }
        }

        audit("RESERVATION_NO_SHOW", "RESERVATION", String.valueOf(reserveId),
                "标记爽约并扣除信用分 " + NO_SHOW_CREDIT_DEDUCTION + " 分: " + reservation.getPersonId());
        return new AdminReservationActionResponse(reserveId, "no_show");
    }

    private Reservation requireReservation(Long reserveId) {
        Reservation reservation = reservationMapper.selectById(reserveId);
        if (reservation == null) {
            throw new BusinessException(ResultCode.RESERVATION_NOT_FOUND.getCode(), "预约不存在");
        }
        return reservation;
    }

    // ==================== 公告管理 ====================

    @Override
    @Transactional
    public void updateAnnouncement(Long announcementId, AnnouncementUpdateRequest request) {
        Announcement announcement = announcementMapper.selectById(announcementId);
        if (announcement == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "公告不存在");
        }
        announcement.setTitle(request.getTitle());
        announcement.setContent(request.getContent());
        announcementMapper.updateById(announcement);

        audit("ANNOUNCEMENT_UPDATE", "ANNOUNCEMENT", String.valueOf(announcementId),
                "更新公告: " + request.getTitle());
    }

    // ==================== 审计日志 ====================

    @Override
    public PageResult<AdminAuditLogResponse> getAuditLogs(Integer pageNum, Integer pageSize) {
        Page<AdminAuditLog> page = adminAuditLogMapper.selectPage(
                new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<AdminAuditLog>().orderByDesc(AdminAuditLog::getCreateTime));

        List<AdminAuditLogResponse> responseList = page.getRecords().stream().map(log -> {
            AdminAuditLogResponse response = new AdminAuditLogResponse();
            response.setAuditId(log.getId());
            response.setOperatorPersonId(log.getOperatorPersonId());
            response.setOperatorName(log.getOperatorName());
            response.setAction(log.getAction());
            response.setTargetType(log.getTargetType());
            response.setTargetId(log.getTargetId());
            response.setDetail(log.getDetail());
            response.setCreateTime(log.getCreateTime());
            return response;
        }).collect(Collectors.toList());

        return new PageResult<>(
                page.getTotal(),
                (int) page.getPages(),
                (int) page.getCurrent(),
                (int) page.getSize(),
                responseList
        );
    }

    /**
     * 记录管理员操作审计日志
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
            // 审计失败不影响主流程
        }
    }
}
