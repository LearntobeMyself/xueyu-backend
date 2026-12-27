package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.example.xueyu.mapper.PartnerPointsRankingMapper;
import org.example.xueyu.mapper.PartnerRelationMapper;
import org.example.xueyu.mapper.PointsLedgerMapper;
import org.example.xueyu.mapper.PointsRankingMapper;
import org.example.xueyu.mapper.UserMapper;
import org.example.xueyu.model.entity.PartnerPointsRanking;
import org.example.xueyu.model.entity.PartnerRelation;
import org.example.xueyu.model.entity.PointsLedger;
import org.example.xueyu.model.entity.PointsRanking;
import org.example.xueyu.model.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PointsServiceImplAwardTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private PointsRankingMapper pointsRankingMapper;

    @Mock
    private PartnerRelationMapper partnerRelationMapper;

    @Mock
    private PartnerPointsRankingMapper partnerPointsRankingMapper;

    @Mock
    private PointsLedgerMapper pointsLedgerMapper;

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private PointsServiceImpl service;

    @BeforeEach
    void initMybatisPlusCache() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, PointsRanking.class);
        TableInfoHelper.initTableInfo(assistant, PartnerRelation.class);
        TableInfoHelper.initTableInfo(assistant, PartnerPointsRanking.class);
    }

    @Test
    void awardUpdatesBalanceLedgerAndBothRankings() {
        User user = new User();
        user.setPersonId("2024091204005");
        user.setSeasonName("2026秋季赛季");
        user.setPersonalPoints(10);
        when(userMapper.selectByPersonIdForUpdate("2024091204005")).thenReturn(user);

        boolean changed = service.changePoints(
                "2024091204005", 10, "预约学习1小时", "RESERVE_CHECKOUT:1", true);

        ArgumentCaptor<PointsLedger> ledger = ArgumentCaptor.forClass(PointsLedger.class);
        ArgumentCaptor<PointsRanking> ranking = ArgumentCaptor.forClass(PointsRanking.class);
        verify(pointsLedgerMapper).insert(ledger.capture());
        verify(pointsRankingMapper).insert(ranking.capture());
        assertTrue(changed);
        assertEquals(10, ledger.getValue().getChangePoints());
        assertEquals(20, ledger.getValue().getCurrentPoints());
        assertEquals("RESERVE_CHECKOUT:1", ledger.getValue().getBizKey());
        assertEquals(20, ranking.getValue().getPoints());
        assertEquals(20, user.getPersonalPoints());
        verify(jdbcTemplate).update("{call update_points_ranking(?)}", "2026秋季赛季");
        verify(jdbcTemplate).update("{call update_partner_points_ranking(?)}", "2026秋季赛季");
    }

    @Test
    void rankingFailureIsNotSwallowed() {
        User user = new User();
        user.setPersonId("2024091204005");
        user.setSeasonName("2026秋季赛季");
        user.setPersonalPoints(0);
        when(userMapper.selectByPersonIdForUpdate("2024091204005")).thenReturn(user);
        when(jdbcTemplate.update(anyString(), org.mockito.ArgumentMatchers.<Object>any()))
                .thenThrow(new DataAccessResourceFailureException("ranking down"));

        assertThrows(DataAccessResourceFailureException.class,
                () -> service.changePoints(
                        "2024091204005", 10, "番茄钟学习20分钟", "POMODORO_CLOSE:1", true));
    }

    @Test
    void zeroPointsDoesNotWrite() {
        boolean changed = service.changePoints(
                "2024091204005", 0, "不足时长", "POMODORO_CLOSE:1", true);

        assertFalse(changed);
        verify(pointsLedgerMapper, never()).insert(any(PointsLedger.class));
        verify(jdbcTemplate, never()).update(anyString(), any(Object.class));
    }

    @Test
    void duplicateBusinessKeyDoesNotChangeBalanceAgain() {
        User user = new User();
        user.setPersonId("2024091204005");
        user.setSeasonName("2026秋季赛季");
        user.setPersonalPoints(10);
        when(userMapper.selectByPersonIdForUpdate("2024091204005")).thenReturn(user);
        when(pointsLedgerMapper.insert(any(PointsLedger.class)))
                .thenThrow(new DuplicateKeyException("duplicate biz_key"));

        boolean changed = service.changePoints(
                "2024091204005", 10, "预约学习1小时", "RESERVE_CHECKOUT:1", true);

        assertFalse(changed);
        assertEquals(10, user.getPersonalPoints());
        verify(userMapper, never()).updateById(any(User.class));
        verify(pointsRankingMapper, never()).insert(any(PointsRanking.class));
        verify(jdbcTemplate, never()).update(anyString(), any(Object.class));
    }
}
