package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import org.example.xueyu.mapper.AdminAuditLogMapper;
import org.example.xueyu.mapper.ReservationMapper;
import org.example.xueyu.mapper.UserMapper;
import org.example.xueyu.model.entity.AdminAuditLog;
import org.example.xueyu.model.entity.Reservation;
import org.example.xueyu.model.entity.User;
import org.example.xueyu.service.CreditService;
import org.example.xueyu.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ReservationNoShowService {

    static final int NO_SHOW_CREDIT_DEDUCTION = 5;

    @Autowired
    private ReservationMapper reservationMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private AdminAuditLogMapper adminAuditLogMapper;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private CreditService creditService;

    public List<Long> findDueReservationIds(LocalDateTime now) {
        return reservationMapper.selectList(new LambdaQueryWrapper<Reservation>()
                        .select(Reservation::getId)
                        .eq(Reservation::getStatus, "未开始")
                        .isNull(Reservation::getCheckInTime)
                        .apply("TIMESTAMP(reserve_date, end_time) < {0}", now))
                .stream()
                .map(Reservation::getId)
                .toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean markExpired(Long reserveId) {
        int updated = reservationMapper.update(null, new LambdaUpdateWrapper<Reservation>()
                .set(Reservation::getStatus, "已爽约")
                .eq(Reservation::getId, reserveId)
                .eq(Reservation::getStatus, "未开始")
                .isNull(Reservation::getCheckInTime));
        if (updated != 1) {
            return false;
        }

        Reservation reservation = reservationMapper.selectById(reserveId);
        if (reservation == null) {
            return true;
        }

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

        AdminAuditLog auditLog = new AdminAuditLog();
        auditLog.setOperatorPersonId("system");
        auditLog.setOperatorName("系统");
        auditLog.setAction("RESERVATION_NO_SHOW");
        auditLog.setTargetType("RESERVATION");
        auditLog.setTargetId(String.valueOf(reserveId));
        auditLog.setDetail("自动标记爽约并扣除信用分 " + NO_SHOW_CREDIT_DEDUCTION + " 分: " + reservation.getPersonId());
        adminAuditLogMapper.insert(auditLog);
        return true;
    }
}
