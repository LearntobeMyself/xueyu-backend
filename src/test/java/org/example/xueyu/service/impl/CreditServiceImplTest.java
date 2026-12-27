package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.mapper.CreditRecordMapper;
import org.example.xueyu.mapper.UserMapper;
import org.example.xueyu.model.entity.CreditRecord;
import org.example.xueyu.model.entity.User;
import org.example.xueyu.service.CreditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreditServiceImplTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private CreditRecordMapper creditRecordMapper;

    @InjectMocks
    private CreditServiceImpl service;

    @BeforeEach
    void initTables() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, User.class);
        TableInfoHelper.initTableInfo(assistant, CreditRecord.class);
    }

    @Test
    void deductionStopsAtZeroAndRecordsActualDelta() {
        User user = user("2024091204005", 3);
        when(userMapper.selectByPersonIdForUpdate("2024091204005")).thenReturn(user);

        CreditService.CreditChange change = service.changeCredit("2024091204005", -5, "预约爽约", true);

        ArgumentCaptor<CreditRecord> record = ArgumentCaptor.forClass(CreditRecord.class);
        verify(creditRecordMapper).insert(record.capture());
        assertEquals(-3, change.actualDelta());
        assertEquals(0, change.newScore());
        assertEquals(-3, record.getValue().getChangeScore());
        assertEquals(1, record.getValue().getCanAppeal());
    }

    @Test
    void zeroActualChangeDoesNotWriteLedger() {
        User user = user("2024091204005", 0);
        when(userMapper.selectByPersonIdForUpdate("2024091204005")).thenReturn(user);

        CreditService.CreditChange change = service.changeCredit("2024091204005", -5, "预约爽约", true);

        assertEquals(0, change.actualDelta());
        assertNull(change.record());
        verify(creditRecordMapper, never()).insert(any(CreditRecord.class));
    }

    @Test
    void reservationGateRejectsScoreBelowMinimum() {
        when(userMapper.selectByPersonIdForUpdate("2024091204005")).thenReturn(user("2024091204005", 59));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.requireReservationCredit("2024091204005"));

        assertEquals(403, exception.getCode());
        assertEquals("信用分低于60分，暂不可创建预约", exception.getMessage());
    }

    @Test
    void reservationGateAllowsMinimumScore() {
        when(userMapper.selectByPersonIdForUpdate("2024091204005")).thenReturn(user("2024091204005", 60));

        service.requireReservationCredit("2024091204005");
    }

    private User user(String personId, int score) {
        User user = new User();
        user.setPersonId(personId);
        user.setCreditScore(score);
        return user;
    }
}
