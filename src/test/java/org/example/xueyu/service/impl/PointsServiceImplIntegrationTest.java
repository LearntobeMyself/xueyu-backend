package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.config.GlobalConfig;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import org.apache.ibatis.session.SqlSessionFactory;
import org.example.xueyu.config.MyMetaObjectHandler;
import org.example.xueyu.mapper.PartnerPointsRankingMapper;
import org.example.xueyu.mapper.PartnerRelationMapper;
import org.example.xueyu.mapper.PomodoroMapper;
import org.example.xueyu.mapper.PointsLedgerMapper;
import org.example.xueyu.mapper.PointsRankingMapper;
import org.example.xueyu.mapper.ReservationMapper;
import org.example.xueyu.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Testcontainers(disabledWithoutDocker = true)
@SuppressWarnings("resource")
class PointsServiceImplIntegrationTest {

    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("xueyu_points_test")
            .withUsername("xueyu")
            .withPassword("xueyu");

    private DataSource dataSource;
    private TransactionTemplate transactionTemplate;
    private PointsServiceImpl service;
    private PointsRankingMapper pointsRankingMapper;
    private JdbcTemplate jdbcTemplate;
    private ReservationMapper reservationMapper;
    private PomodoroMapper pomodoroMapper;

    @BeforeEach
    void setUp() throws Exception {
        DriverManagerDataSource mysqlDataSource = new DriverManagerDataSource();
        mysqlDataSource.setDriverClassName(MYSQL.getDriverClassName());
        mysqlDataSource.setUrl(MYSQL.getJdbcUrl());
        mysqlDataSource.setUsername(MYSQL.getUsername());
        mysqlDataSource.setPassword(MYSQL.getPassword());
        dataSource = mysqlDataSource;
        transactionTemplate = new TransactionTemplate(new DataSourceTransactionManager(dataSource));

        MybatisSqlSessionFactoryBean factoryBean = new MybatisSqlSessionFactoryBean();
        factoryBean.setDataSource(dataSource);
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.addMapper(UserMapper.class);
        configuration.addMapper(PointsLedgerMapper.class);
        configuration.addMapper(ReservationMapper.class);
        configuration.addMapper(PomodoroMapper.class);
        factoryBean.setConfiguration(configuration);
        GlobalConfig globalConfig = new GlobalConfig();
        globalConfig.setMetaObjectHandler(new MyMetaObjectHandler());
        factoryBean.setGlobalConfig(globalConfig);
        factoryBean.afterPropertiesSet();
        SqlSessionFactory sessionFactory = factoryBean.getObject();
        SqlSessionTemplate sessionTemplate = new SqlSessionTemplate(sessionFactory);

        service = new PointsServiceImpl();
        ReflectionTestUtils.setField(service, "userMapper", sessionTemplate.getMapper(UserMapper.class));
        ReflectionTestUtils.setField(service, "pointsLedgerMapper", sessionTemplate.getMapper(PointsLedgerMapper.class));
        reservationMapper = sessionTemplate.getMapper(ReservationMapper.class);
        pomodoroMapper = sessionTemplate.getMapper(PomodoroMapper.class);

        pointsRankingMapper = mock(PointsRankingMapper.class);
        PartnerRelationMapper partnerRelationMapper = mock(PartnerRelationMapper.class);
        PartnerPointsRankingMapper partnerPointsRankingMapper = mock(PartnerPointsRankingMapper.class);
        jdbcTemplate = mock(JdbcTemplate.class);
        when(partnerRelationMapper.selectList(any())).thenReturn(List.of());
        ReflectionTestUtils.setField(service, "pointsRankingMapper", pointsRankingMapper);
        ReflectionTestUtils.setField(service, "partnerRelationMapper", partnerRelationMapper);
        ReflectionTestUtils.setField(service, "partnerPointsRankingMapper", partnerPointsRankingMapper);
        ReflectionTestUtils.setField(service, "jdbcTemplate", jdbcTemplate);

        createSchema();
    }

    @Test
    void sameBusinessKeyIsAppliedOnlyOnceUnderConcurrency() throws Exception {
        try (ExecutorService executor = Executors.newFixedThreadPool(8)) {
            List<Future<Boolean>> results = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                results.add(executor.submit(() -> inTransaction(
                        "RESERVE_CHECKOUT:1", 10, false)));
            }

            int changedCount = 0;
            for (Future<Boolean> result : results) {
                if (result.get()) {
                    changedCount++;
                }
            }
            assertEquals(1, changedCount);
        }

        assertEquals(10, queryInt("SELECT personal_points FROM `user` WHERE person_id='2024091204005'"));
        assertEquals(1, queryInt("SELECT COUNT(*) FROM points_ledger"));
    }

    @Test
    void differentBusinessKeysDoNotLosePointsUnderConcurrency() throws Exception {
        try (ExecutorService executor = Executors.newFixedThreadPool(8)) {
            List<Future<Boolean>> results = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                int eventId = i;
                results.add(executor.submit(() -> inTransaction(
                        "POMODORO_CLOSE:" + eventId, 10, false)));
            }
            for (Future<Boolean> result : results) {
                assertEquals(true, result.get());
            }
        }

        assertEquals(200, queryInt("SELECT personal_points FROM `user` WHERE person_id='2024091204005'"));
        assertEquals(20, queryInt("SELECT COUNT(*) FROM points_ledger"));
    }

    @Test
    void rankingFailureRollsBackBalanceAndLedger() throws Exception {
        when(pointsRankingMapper.selectOne(any())).thenReturn(null);
        when(jdbcTemplate.update(anyString(), org.mockito.ArgumentMatchers.<Object>any()))
                .thenThrow(new DataAccessResourceFailureException("ranking down"));

        assertThrows(DataAccessResourceFailureException.class,
                () -> inTransaction("RESERVE_CHECKOUT:1", 10, true));

        assertEquals(0, queryInt("SELECT personal_points FROM `user` WHERE person_id='2024091204005'"));
        assertEquals(0, queryInt("SELECT COUNT(*) FROM points_ledger"));
    }

    @Test
    void checkoutAndPomodoroCloseCanOnlyBeClaimedOnce() {
        LocalDateTime now = LocalDateTime.now();

        assertEquals(1, reservationMapper.checkOutIfInProgress(1, now));
        assertEquals(0, reservationMapper.checkOutIfInProgress(1, now.plusSeconds(1)));
        assertEquals(1, pomodoroMapper.closeIfOpen(1L, now));
        assertEquals(0, pomodoroMapper.closeIfOpen(1L, now.plusSeconds(1)));
    }

    private boolean inTransaction(String bizKey, int pointsDelta, boolean refreshRankings) {
        return Boolean.TRUE.equals(transactionTemplate.execute(status -> service.changePoints(
                "2024091204005", pointsDelta, "测试积分", bizKey, refreshRankings)));
    }

    private void createSchema() throws Exception {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("DROP TABLE IF EXISTS points_ledger");
            statement.execute("DROP TABLE IF EXISTS reservation");
            statement.execute("DROP TABLE IF EXISTS pomodoro");
            statement.execute("DROP TABLE IF EXISTS `user`");
            statement.execute("""
                    CREATE TABLE `user` (
                        id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                        person_id VARCHAR(13) NOT NULL UNIQUE,
                        season_name VARCHAR(50),
                        personal_points INT DEFAULT 0
                    ) ENGINE=InnoDB
                    """);
            statement.execute("""
                    CREATE TABLE points_ledger (
                        id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                        person_id VARCHAR(13) NOT NULL,
                        season_name VARCHAR(50),
                        change_type VARCHAR(10) NOT NULL,
                        change_points INT NOT NULL,
                        current_points INT NOT NULL,
                        reason VARCHAR(200) NOT NULL,
                        biz_key VARCHAR(100),
                        create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        UNIQUE KEY uk_points_ledger_biz_key (biz_key)
                    ) ENGINE=InnoDB
                    """);
            statement.execute("""
                    CREATE TABLE reservation (
                        id BIGINT NOT NULL PRIMARY KEY,
                        status VARCHAR(20) NOT NULL,
                        check_in_time DATETIME,
                        check_out_time DATETIME
                    ) ENGINE=InnoDB
                    """);
            statement.execute("""
                    CREATE TABLE pomodoro (
                        id BIGINT NOT NULL PRIMARY KEY,
                        close_time DATETIME
                    ) ENGINE=InnoDB
                    """);
            statement.execute("""
                    INSERT INTO `user`(person_id, season_name, personal_points)
                    VALUES ('2024091204005', '2026秋季赛季', 0)
                    """);
            statement.execute("""
                    INSERT INTO reservation(id, status, check_in_time)
                    VALUES (1, '进行中', NOW())
                    """);
            statement.execute("INSERT INTO pomodoro(id, close_time) VALUES (1, NULL)");
        }
    }

    private int queryInt(String sql) throws Exception {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            result.next();
            return result.getInt(1);
        }
    }
}
