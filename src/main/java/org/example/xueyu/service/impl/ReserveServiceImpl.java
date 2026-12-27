package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.common.result.ResultCode;
import org.example.xueyu.mapper.ReservationMapper;
import org.example.xueyu.mapper.SeatMapper;
import org.example.xueyu.mapper.StudyRoomMapper;
import org.example.xueyu.mapper.UserMapper;
import org.example.xueyu.service.impl.PointsServiceImpl;
import org.example.xueyu.model.dto.request.reserve.ReserveCreateRequest;
import org.example.xueyu.model.dto.response.reserve.ReserveCheckInResponse;
import org.example.xueyu.model.dto.response.reserve.ReserveCheckOutResponse;
import org.example.xueyu.model.dto.response.reserve.ReserveCreateResponse;
import org.example.xueyu.model.dto.response.reserve.ReserveInfoResponse;
import org.example.xueyu.model.entity.Reservation;
import org.example.xueyu.model.entity.Seat;
import org.example.xueyu.model.entity.StudyRoom;
import org.example.xueyu.model.entity.User;
import org.example.xueyu.model.dto.kafka.NoShowScoreRequestMessage;
import org.example.xueyu.service.CreditService;
import org.example.xueyu.service.KafkaProducerService;
import org.example.xueyu.service.ReserveService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import lombok.extern.slf4j.Slf4j;

import java.sql.SQLException;
import java.sql.SQLTimeoutException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ReserveServiceImpl implements ReserveService {

    @Autowired
    private ReservationMapper reservationMapper;

    @Autowired
    private SeatMapper seatMapper;

    @Autowired
    private StudyRoomMapper studyRoomMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private PointsServiceImpl pointsService;

    @Autowired
    private KafkaProducerService kafkaProducerService;

    @Autowired
    private CreditService creditService;

    @Value("${xueyu.appointment.no-show-score-enabled:true}")
    private boolean noShowScoreEnabled = true;

    private static final ObjectMapper objectMapper = new ObjectMapper();
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReserveCreateResponse createReservation(ReserveCreateRequest request) {
        // 1. 获取当前用户personId
        String currentPersonId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        creditService.requireReservationCredit(currentPersonId);
        
        // 2. 锁定座位行；同一座位的冲突检查和插入在事务内串行执行
        Seat seat = lockSeat(request.getSeatId());
        if (seat == null) {
            throw new BusinessException(ResultCode.SEAT_NOT_FOUND.getCode(), ResultCode.SEAT_NOT_FOUND.getMessage());
        }
        
        // 3. 校验座位状态（1=空闲，0=不可用）
        if (seat.getStatus() == 0) {
            throw new BusinessException(ResultCode.BUSINESS_CONFLICT.getCode(), "该座位当前不可用");
        }
        
        // 4. 校验预约日期（仅限今日或明日）
        LocalDate today = LocalDate.now();
        LocalDate tomorrow = today.plusDays(1);
        if (!request.getReserveDate().isEqual(today) && !request.getReserveDate().isEqual(tomorrow)) {
            throw new BusinessException(ResultCode.INVALID_PARAM.getCode(), "仅支持预约今日或明日的座位");
        }
        
        // 5. 解析开始和结束时间
        LocalTime startTime = LocalTime.parse(request.getStartTime(), TIME_FORMATTER);
        LocalTime endTime = LocalTime.parse(request.getEndTime(), TIME_FORMATTER);
        
        // 6. 校验时间范围（08:00-22:00）
        LocalTime openTime = LocalTime.of(8, 0);
        LocalTime closeTime = LocalTime.of(22, 0);
        if (startTime.isBefore(openTime) || endTime.isAfter(closeTime) || startTime.isAfter(closeTime)) {
            throw new BusinessException(ResultCode.INVALID_PARAM.getCode(), "预约时间必须在08:00-22:00范围内");
        }
        
        // 7. 校验结束时间必须大于开始时间
        if (!endTime.isAfter(startTime)) {
            throw new BusinessException(ResultCode.INVALID_PARAM.getCode(), "结束时间必须大于开始时间");
        }
        
        // 8. 锁内重新检查时段冲突
        checkTimeConflict(request.getSeatId(), request.getReserveDate(), startTime, endTime, null);
        
        // 9. 校验userList中的用户是否都存在
        for (String personId : request.getUserList()) {
            User user = userMapper.selectByPersonId(personId);
            if (user == null) {
                throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "用户" + personId + "不存在");
            }
        }
        
        // 10. 确保发起人在userList中
        if (!request.getUserList().contains(currentPersonId)) {
            throw new BusinessException(ResultCode.INVALID_PARAM.getCode(), "预约发起人必须在参与人列表中");
        }
        
        // 11. 创建预约记录
        Reservation reservation = new Reservation();
        reservation.setSeatId(request.getSeatId());
        reservation.setPersonId(currentPersonId);
        reservation.setReserveDate(request.getReserveDate());
        reservation.setStartTime(startTime);
        reservation.setEndTime(endTime);
        reservation.setStatus("未开始");
        
        // 将userList转换为JSON字符串
        try {
            reservation.setUserList(objectMapper.writeValueAsString(request.getUserList()));
        } catch (JsonProcessingException e) {
            throw new BusinessException(ResultCode.SYSTEM_ERROR.getCode(), "用户列表序列化失败");
        }
        
        reservationMapper.insert(reservation);

        // 12. 事务提交后再触发爽约风险打分，避免持有座位行锁期间访问 Kafka，
        //     也避免预约最终回滚时仍向 ML 发出消息。
        scheduleNoShowScore(reservation, currentPersonId);

        // 13. 构建响应
        StudyRoom room = studyRoomMapper.selectById(seat.getRoomId());
        ReserveCreateResponse response = new ReserveCreateResponse();
        response.setReserveId(reservation.getId());
        response.setSeatId(request.getSeatId());
        response.setRoomName(room != null ? room.getRoomName() : "");
        response.setReserveDate(request.getReserveDate());
        response.setStartTime(request.getStartTime());
        response.setEndTime(request.getEndTime());
        response.setStatus("未开始");
        
        return response;
    }
    
    private Seat lockSeat(Integer seatId) {
        try {
            return seatMapper.selectByIdForUpdate(seatId);
        } catch (RuntimeException exception) {
            if (isSeatLockTimeout(exception)) {
                throw new BusinessException(ResultCode.BUSINESS_CONFLICT.getCode(), "预约请求繁忙，请稍后重试");
            }
            throw exception;
        }
    }

    private boolean isSeatLockTimeout(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof QueryTimeoutException
                    || current instanceof CannotAcquireLockException
                    || current instanceof SQLTimeoutException) {
                return true;
            }
            if (current instanceof SQLException sqlException
                    && (sqlException.getErrorCode() == 1205 || sqlException.getErrorCode() == 3572)) {
                return true;
            }
            Throwable next = current.getCause();
            if (next == current) {
                return false;
            }
            current = next;
        }
        return false;
    }

    private void scheduleNoShowScore(Reservation reservation, String personId) {
        if (!noShowScoreEnabled) {
            return;
        }
        NoShowScoreRequestMessage scoreMsg = new NoShowScoreRequestMessage();
        scoreMsg.setRequestId(UUID.randomUUID().toString());
        scoreMsg.setReservationId(reservation.getId());
        scoreMsg.setPersonId(personId);
        scoreMsg.setTimestamp(System.currentTimeMillis());
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    sendNoShowScore(scoreMsg);
                }
            });
            return;
        }
        sendNoShowScore(scoreMsg);
    }

    private void sendNoShowScore(NoShowScoreRequestMessage scoreMsg) {
        try {
            kafkaProducerService.sendNoShowScoreRequest(scoreMsg);
        } catch (Exception exception) {
            log.warn("触发爽约打分失败（不影响预约） - ReservationId: {}, 原因: {}",
                    scoreMsg.getReservationId(), exception.getMessage());
        }
    }

    /**
     * 检查时间冲突
     */
    private void checkTimeConflict(Integer seatId, LocalDate reserveDate, LocalTime startTime, LocalTime endTime, Long excludeReserveId) {
        LambdaQueryWrapper<Reservation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Reservation::getSeatId, seatId)
               .eq(Reservation::getReserveDate, reserveDate)
               .notIn(Reservation::getStatus, "已取消", "已爽约");
        
        if (excludeReserveId != null) {
            wrapper.ne(Reservation::getId, excludeReserveId);
        }
        
        List<Reservation> reservations = reservationMapper.selectList(wrapper);
        
        // 检查是否有时间重叠
        for (Reservation r : reservations) {
            // 时间重叠条件：新预约的开始时间 < 已有预约的结束时间 && 新预约的结束时间 > 已有预约的开始时间
            if (startTime.isBefore(r.getEndTime()) && endTime.isAfter(r.getStartTime())) {
                throw new BusinessException(ResultCode.BUSINESS_CONFLICT.getCode(), 
                    "该座位在 " + r.getStartTime().format(TIME_FORMATTER) + "-" + r.getEndTime().format(TIME_FORMATTER) + " 时段已被预约");
            }
        }
    }

    @Override
    public PageResult<ReserveInfoResponse> getMyReserveList(String status, Integer pageNum, Integer pageSize) {
        // 1. 获取当前用户personId
        String currentPersonId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        
        // 2. 构建查询条件
        LambdaQueryWrapper<Reservation> wrapper = new LambdaQueryWrapper<>();
        
        // 查询当前用户作为发起人或参与人的预约
        wrapper.and(w -> w.eq(Reservation::getPersonId, currentPersonId)
                         .or()
                         .like(Reservation::getUserList, currentPersonId));
        
        // 如果指定了状态，添加状态过滤
        if (status != null && !status.isEmpty()) {
            wrapper.eq(Reservation::getStatus, status);
        }
        
        wrapper.orderByDesc(Reservation::getCreateTime);
        
        // 3. 分页查询
        Page<Reservation> page = new Page<>(pageNum, pageSize);
        Page<Reservation> result = reservationMapper.selectPage(page, wrapper);
        
        // 4. 转换为响应DTO
        List<ReserveInfoResponse> responseList = result.getRecords().stream().map(reservation -> {
            ReserveInfoResponse dto = new ReserveInfoResponse();
            dto.setReserveId(reservation.getId());
            dto.setSeatId(reservation.getSeatId());
            dto.setReserveDate(reservation.getReserveDate());
            dto.setStartTime(reservation.getStartTime().format(TIME_FORMATTER));
            dto.setEndTime(reservation.getEndTime().format(TIME_FORMATTER));
            dto.setStatus(reservation.getStatus());
            dto.setCreateTime(reservation.getCreateTime());
            dto.setCheckInTime(reservation.getCheckInTime());
            dto.setCheckOutTime(reservation.getCheckOutTime());
            
            // 解析userList
            try {
                if (reservation.getUserList() != null) {
                    dto.setUserList(objectMapper.readValue(reservation.getUserList(), new TypeReference<List<String>>() {}));
                } else {
                    dto.setUserList(new ArrayList<>());
                }
            } catch (JsonProcessingException e) {
                dto.setUserList(new ArrayList<>());
            }
            
            // 获取自习室信息
            Seat seat = seatMapper.selectById(reservation.getSeatId());
            if (seat != null) {
                dto.setRoomId(seat.getRoomId());
                StudyRoom room = studyRoomMapper.selectById(seat.getRoomId());
                if (room != null) {
                    dto.setRoomName(room.getRoomName());
                }
            }
            
            return dto;
        }).collect(Collectors.toList());
        
        return new PageResult<>(result.getTotal(), (int) result.getPages(), (int) result.getCurrent(), (int) result.getSize(), responseList);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelReservation(Integer reserveId) {
        // 1. 获取当前用户personId
        String currentPersonId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        
        // 2. 查询预约记录
        Reservation reservation = reservationMapper.selectById(reserveId);
        if (reservation == null) {
            throw new BusinessException(ResultCode.RESERVATION_NOT_FOUND.getCode(), ResultCode.RESERVATION_NOT_FOUND.getMessage());
        }
        
        // 3. 校验是否为预约发起人
        if (!reservation.getPersonId().equals(currentPersonId)) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "仅预约发起人可以取消预约");
        }
        
        // 4. 校验预约状态（仅允许取消“未开始”的预约）
        if (!"未开始".equals(reservation.getStatus())) {
            throw new BusinessException(ResultCode.BUSINESS_CONFLICT.getCode(), "仅可取消状态为'未开始'的预约");
        }
        
        // 5. 校验预约开始时间必须大于当前时间
        LocalDateTime reserveStartDateTime = LocalDateTime.of(reservation.getReserveDate(), reservation.getStartTime());
        if (LocalDateTime.now().isAfter(reserveStartDateTime)) {
            throw new BusinessException(ResultCode.BUSINESS_CONFLICT.getCode(), "预约已开始或已结束，无法取消");
        }
        
        // 6. 更新预约状态为已取消
        reservation.setStatus("已取消");
        reservationMapper.updateById(reservation);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReserveCheckInResponse checkIn(Integer reserveId) {
        // 1. 获取当前用户personId
        String currentPersonId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        
        // 2. 查询预约记录
        Reservation reservation = reservationMapper.selectById(reserveId);
        if (reservation == null) {
            throw new BusinessException(ResultCode.RESERVATION_NOT_FOUND.getCode(), ResultCode.RESERVATION_NOT_FOUND.getMessage());
        }
        
        // 3. 校验是否为预约发起人
        if (!reservation.getPersonId().equals(currentPersonId)) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "仅预约发起人才可以签到");
        }
        
        // 4. 校验预约状态（仅允许“未开始”状态的预约）
        if (!"未开始".equals(reservation.getStatus())) {
            throw new BusinessException(ResultCode.BUSINESS_CONFLICT.getCode(), "仅可签到状态为'未开始'的预约");
        }
        
        // 5. 校验是否已经签到
        if (reservation.getCheckInTime() != null) {
            throw new BusinessException(ResultCode.BUSINESS_CONFLICT.getCode(), "该预约已签到，不可重复签到");
        }
        
        // 6. 校验时间（当前时间 >= 预约开始时间 且 < 预约结束时间）
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime reserveStartDateTime = LocalDateTime.of(reservation.getReserveDate(), reservation.getStartTime());
        LocalDateTime reserveEndDateTime = LocalDateTime.of(reservation.getReserveDate(), reservation.getEndTime());
        
        if (now.isBefore(reserveStartDateTime)) {
            throw new BusinessException(ResultCode.INVALID_PARAM.getCode(), "预约尚未开始，无法签到");
        }
        if (now.isAfter(reserveEndDateTime)) {
            throw new BusinessException(ResultCode.INVALID_PARAM.getCode(), "预约已结束，无法签到");
        }
        
        // 7. 记录签到时间，更新状态为进行中
        reservation.setCheckInTime(now);
        reservation.setStatus("进行中");
        reservationMapper.updateById(reservation);
        
        // 8. 计算剩余时长
        Duration remainingDuration = Duration.between(now, reserveEndDateTime);
        long hours = remainingDuration.toHours();
        long minutes = remainingDuration.toMinutesPart();
        long seconds = remainingDuration.toSecondsPart();
        String remainingTime = String.format("%02d:%02d:%02d", hours, minutes, seconds);
        
        // 9. 构建响应
        ReserveCheckInResponse response = new ReserveCheckInResponse();
        response.setReserveId(reservation.getId());
        response.setStatus(reservation.getStatus());
        response.setCheckInTime(reservation.getCheckInTime());
        response.setRemainingTime(remainingTime);
        
        return response;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReserveCheckOutResponse checkOut(Integer reserveId) {
        // 1. 获取当前用户personId
        String currentPersonId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        
        // 2. 查询预约记录
        Reservation reservation = reservationMapper.selectById(reserveId);
        if (reservation == null) {
            throw new BusinessException(ResultCode.RESERVATION_NOT_FOUND.getCode(), ResultCode.RESERVATION_NOT_FOUND.getMessage());
        }
        
        // 3. 校验是否为预约发起人
        if (!reservation.getPersonId().equals(currentPersonId)) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "仅预约发起人才可以签退");
        }
        
        // 4. 校验预约状态（仅允许“进行中”状态的预约）
        if (!"进行中".equals(reservation.getStatus())) {
            throw new BusinessException(ResultCode.BUSINESS_CONFLICT.getCode(), "仅可签退状态为'进行中'的预约");
        }
        
        // 5. 校验必须已签到
        if (reservation.getCheckInTime() == null) {
            throw new BusinessException(ResultCode.BUSINESS_CONFLICT.getCode(), "该预约尚未签到，无法签退");
        }
        
        // 6. 校验时间（当前时间 <= 预约结束时间 + 30分钟宽限期）
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime reserveEndDateTime = LocalDateTime.of(reservation.getReserveDate(), reservation.getEndTime());
        LocalDateTime gracePeriodEnd = reserveEndDateTime.plusMinutes(30);
        
        if (now.isAfter(gracePeriodEnd)) {
            throw new BusinessException(ResultCode.INVALID_PARAM.getCode(), "已超过签退宽限期（预约结束后30分钟），无法签退");
        }
        
        // 7. 记录签退时间，更新状态为已结束
        int checkedOut = reservationMapper.checkOutIfInProgress(reserveId, now);
        if (checkedOut != 1) {
            throw new BusinessException(ResultCode.BUSINESS_CONFLICT.getCode(), "仅可签退状态为'进行中'的预约");
        }
        reservation.setCheckOutTime(now);
        reservation.setStatus("已结束");
        
        // 8. 计算实际使用时长
        Duration actualDuration = Duration.between(reservation.getCheckInTime(), now);
        long hours = actualDuration.toHours();
        long minutes = actualDuration.toMinutesPart();
        long seconds = actualDuration.toSecondsPart();
        String actualDurationStr = String.format("%02d:%02d:%02d", hours, minutes, seconds);
        
        // 9. 根据学习时长增加积分：每满1小时加10分，未满1小时不加分
        if (hours > 0) {
            int pointsToAdd = (int) (hours * 10);
            pointsService.changePoints(
                    currentPersonId,
                    pointsToAdd,
                    "预约学习" + hours + "小时",
                    "RESERVE_CHECKOUT:" + reserveId,
                    true);
        }
        
        // 10. 构建响应
        ReserveCheckOutResponse response = new ReserveCheckOutResponse();
        response.setReserveId(reservation.getId());
        response.setStatus(reservation.getStatus());
        response.setCheckInTime(reservation.getCheckInTime());
        response.setCheckOutTime(reservation.getCheckOutTime());
        response.setActualDuration(actualDurationStr);
        
        return response;
    }
}
