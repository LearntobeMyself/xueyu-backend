package org.example.xueyu.service.impl;

import org.apache.ibatis.exceptions.PersistenceException;
import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.mapper.ReservationMapper;
import org.example.xueyu.mapper.SeatMapper;
import org.example.xueyu.mapper.StudyRoomMapper;
import org.example.xueyu.mapper.UserMapper;
import org.example.xueyu.model.dto.request.reserve.ReserveCreateRequest;
import org.example.xueyu.model.entity.Reservation;
import org.example.xueyu.model.entity.Seat;
import org.example.xueyu.model.entity.User;
import org.example.xueyu.service.CreditService;
import org.example.xueyu.service.KafkaProducerService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReserveServiceImplLockTimeoutTest {

    @Mock
    private SeatMapper seatMapper;

    @Mock
    private ReservationMapper reservationMapper;

    @Mock
    private UserMapper userMapper;

    @Mock
    private StudyRoomMapper studyRoomMapper;

    @Mock
    private KafkaProducerService kafkaProducerService;

    @Mock
    private CreditService creditService;

    @InjectMocks
    private ReserveServiceImpl service;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clear();
        }
    }

    @Test
    void queryTimeoutReturnsRetryableConflict() {
        authenticate();
        when(seatMapper.selectByIdForUpdate(101)).thenThrow(new QueryTimeoutException("statement timeout"));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.createReservation(request()));

        assertEquals(409, exception.getCode());
        assertEquals("预约请求繁忙，请稍后重试", exception.getMessage());
    }

    @Test
    void mysqlLockWaitTimeoutReturnsRetryableConflict() {
        authenticate();
        SQLException lockTimeout = new SQLException("Lock wait timeout exceeded", "HY000", 1205);
        when(seatMapper.selectByIdForUpdate(101))
                .thenThrow(new PersistenceException("lock", new CannotAcquireLockException("lock", lockTimeout)));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.createReservation(request()));

        assertEquals(409, exception.getCode());
        assertEquals("预约请求繁忙，请稍后重试", exception.getMessage());
    }

    @Test
    void unrelatedDatabaseErrorIsNotConvertedToConflict() {
        authenticate();
        when(seatMapper.selectByIdForUpdate(101)).thenThrow(new DataIntegrityViolationException("constraint"));

        assertThrows(DataIntegrityViolationException.class, () -> service.createReservation(request()));
    }

    @Test
    void noShowScoreIsSentOnlyAfterCommit() {
        authenticate();
        Seat seat = new Seat();
        seat.setId(101);
        seat.setStatus(1);
        seat.setRoomId(1);
        when(seatMapper.selectByIdForUpdate(101)).thenReturn(seat);
        when(userMapper.selectByPersonId("2024091204005")).thenReturn(new User());
        when(reservationMapper.insert(any(Reservation.class))).thenAnswer(invocation -> {
            Reservation reservation = invocation.getArgument(0);
            reservation.setId(88L);
            return 1;
        });

        TransactionSynchronizationManager.initSynchronization();
        service.createReservation(request());

        verify(kafkaProducerService, never()).sendNoShowScoreRequest(any());
        for (TransactionSynchronization synchronization : TransactionSynchronizationManager.getSynchronizations()) {
            synchronization.afterCommit();
        }
        verify(kafkaProducerService).sendNoShowScoreRequest(any());
    }

    private void authenticate() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("2024091204005", null, List.of()));
    }

    private ReserveCreateRequest request() {
        ReserveCreateRequest request = new ReserveCreateRequest();
        request.setSeatId(101);
        request.setReserveDate(LocalDate.now());
        request.setStartTime("13:00");
        request.setEndTime("14:00");
        request.setUserList(List.of("2024091204005"));
        return request;
    }
}
