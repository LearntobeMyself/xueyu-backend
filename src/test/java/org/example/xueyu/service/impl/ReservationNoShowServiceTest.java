package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.example.xueyu.mapper.AdminAuditLogMapper;
import org.example.xueyu.mapper.ReservationMapper;
import org.example.xueyu.mapper.UserMapper;
import org.example.xueyu.model.entity.AdminAuditLog;
import org.example.xueyu.model.entity.CreditRecord;
import org.example.xueyu.model.entity.Reservation;
import org.example.xueyu.model.entity.User;
import org.example.xueyu.schedule.ReservationNoShowJob;
import org.example.xueyu.service.CreditService;
import org.example.xueyu.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationNoShowServiceTest {

    @Mock
    private ReservationMapper reservationMapper;

    @Mock
    private UserMapper userMapper;

    @Mock
    private AdminAuditLogMapper adminAuditLogMapper;

    @Mock
    private NotificationService notificationService;

    @Mock
    private CreditService creditService;

    @InjectMocks
    private ReservationNoShowService service;

    @BeforeEach
    void initMybatisPlusCache() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), Reservation.class);
    }

    @Test
    void expiredUncheckedReservationDeductsCreditOnce() {
        when(reservationMapper.update(any(), any())).thenReturn(1);
        Reservation reservation = new Reservation();
        reservation.setId(8L);
        reservation.setPersonId("2024091204005");
        reservation.setStatus("已爽约");
        when(reservationMapper.selectById(8L)).thenReturn(reservation);
        User user = new User();
        user.setPersonId("2024091204005");
        user.setCreditScore(100);
        when(userMapper.selectByPersonId("2024091204005")).thenReturn(user);
        CreditRecord record = new CreditRecord();
        record.setId(21L);
        record.setChangeScore(-5);
        record.setCurrentScore(95);
        when(creditService.changeCredit(eq("2024091204005"), eq(-5), any(), eq(true)))
                .thenReturn(new CreditService.CreditChange(95, -5, record));

        service.markExpired(8L);

        verify(creditService).changeCredit(eq("2024091204005"), eq(-5), any(), eq(true));
        verify(notificationService).create(eq("2024091204005"), eq("CREDIT"), any(), any(), eq(8L),
                eq("CREDIT_RECORD:21:2024091204005"));
        verify(adminAuditLogMapper).insert(any(AdminAuditLog.class));
    }

    @Test
    void alreadyProcessedReservationDoesNotDeductAgain() {
        when(reservationMapper.update(any(), any())).thenReturn(0);

        service.markExpired(8L);

        verify(creditService, never()).changeCredit(anyString(), anyInt(), anyString(), anyBoolean());
        verify(notificationService, never()).create(any(), any(), any(), any(), any(), any());
        verify(adminAuditLogMapper, never()).insert(any(AdminAuditLog.class));
    }

    @Test
    void scanContinuesAfterOneReservationFails() {
        ReservationNoShowService noShowService = org.mockito.Mockito.mock(ReservationNoShowService.class);
        when(noShowService.findDueReservationIds(any())).thenReturn(List.of(1L, 2L));
        org.mockito.Mockito.doThrow(new IllegalStateException("db"))
                .doReturn(true)
                .when(noShowService).markExpired(any());

        new ReservationNoShowJob(noShowService).scanExpiredNoShows();

        verify(noShowService, times(2)).markExpired(any());
    }
}
