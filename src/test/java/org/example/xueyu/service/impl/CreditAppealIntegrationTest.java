package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.config.GlobalConfig;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import org.apache.ibatis.session.SqlSessionFactory;
import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.config.MyMetaObjectHandler;
import org.example.xueyu.mapper.AdminAuditLogMapper;
import org.example.xueyu.mapper.CreditAppealMapper;
import org.example.xueyu.mapper.CreditRecordMapper;
import org.example.xueyu.mapper.UserMapper;
import org.example.xueyu.model.dto.request.admin.CreditAppealReviewRequest;
import org.example.xueyu.model.dto.request.credit.CreditAppealCreateRequest;
import org.example.xueyu.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

@Testcontainers(disabledWithoutDocker = true)
@SuppressWarnings("resource")
class CreditAppealIntegrationTest {

    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("xueyu_credit_test")
            .withUsername("xueyu")
            .withPassword("xueyu");

    private DataSource dataSource;
    private TransactionTemplate transactions;
    private CreditServiceImpl creditService;
    private CreditAppealServiceImpl appealService;
    private NotificationService notificationService;

    @BeforeEach
    void setUp() throws Exception {
        DriverManagerDataSource mysql = new DriverManagerDataSource();
        mysql.setDriverClassName(MYSQL.getDriverClassName());
        mysql.setUrl(MYSQL.getJdbcUrl());
        mysql.setUsername(MYSQL.getUsername());
        mysql.setPassword(MYSQL.getPassword());
        dataSource = mysql;
        transactions = new TransactionTemplate(new DataSourceTransactionManager(dataSource));

        MybatisSqlSessionFactoryBean factoryBean = new MybatisSqlSessionFactoryBean();
        factoryBean.setDataSource(dataSource);
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.addMapper(UserMapper.class);
        configuration.addMapper(CreditRecordMapper.class);
        configuration.addMapper(CreditAppealMapper.class);
        configuration.addMapper(AdminAuditLogMapper.class);
        factoryBean.setConfiguration(configuration);
        GlobalConfig globalConfig = new GlobalConfig();
        globalConfig.setMetaObjectHandler(new MyMetaObjectHandler());
        factoryBean.setGlobalConfig(globalConfig);
        factoryBean.afterPropertiesSet();
        SqlSessionFactory sessionFactory = factoryBean.getObject();
        SqlSessionTemplate sessions = new SqlSessionTemplate(sessionFactory);

        creditService = new CreditServiceImpl();
        ReflectionTestUtils.setField(creditService, "userMapper", sessions.getMapper(UserMapper.class));
        ReflectionTestUtils.setField(creditService, "creditRecordMapper", sessions.getMapper(CreditRecordMapper.class));
        notificationService = mock(NotificationService.class);
        appealService = new CreditAppealServiceImpl();
        ReflectionTestUtils.setField(appealService, "creditAppealMapper", sessions.getMapper(CreditAppealMapper.class));
        ReflectionTestUtils.setField(appealService, "creditRecordMapper", sessions.getMapper(CreditRecordMapper.class));
        ReflectionTestUtils.setField(appealService, "userMapper", sessions.getMapper(UserMapper.class));
        ReflectionTestUtils.setField(appealService, "adminAuditLogMapper", sessions.getMapper(AdminAuditLogMapper.class));
        ReflectionTestUtils.setField(appealService, "creditService", creditService);
        ReflectionTestUtils.setField(appealService, "notificationService", notificationService);
        createSchema();
    }

    @Test
    void concurrentCreditChangesDoNotLoseUpdates() throws Exception {
        insertUser("2024091204005", "用户", "普通用户", 0);
        try (ExecutorService executor = Executors.newFixedThreadPool(8)) {
            List<Future<?>> tasks = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                tasks.add(executor.submit(() -> transactions.executeWithoutResult(status ->
                        creditService.changeCredit("2024091204005", 10, "并发加分", false))));
            }
            for (Future<?> task : tasks) {
                task.get();
            }
        }
        assertEquals(200, queryInt("SELECT credit_score FROM `user` WHERE person_id='2024091204005'"));
        assertEquals(20, queryInt("SELECT COUNT(*) FROM credit_record"));
    }

    @Test
    void oneCreditRecordCanBeAppealedOnlyOnce() throws Exception {
        insertUser("2024091204005", "用户", "普通用户", 95);
        insertRecord(8, "2024091204005", -5, 95, 1);
        login("2024091204005");
        try (ExecutorService executor = Executors.newFixedThreadPool(8)) {
            List<Future<?>> tasks = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                tasks.add(executor.submit(() -> {
                    login("2024091204005");
                    transactions.executeWithoutResult(status -> appealService.submit(appealRequest()));
                }));
            }
            int success = 0;
            for (Future<?> task : tasks) {
                try {
                    task.get();
                    success++;
                } catch (ExecutionException exception) {
                    BusinessException cause = (BusinessException) exception.getCause();
                    assertTrue(cause.getMessage().equals("该信用记录已提交申诉")
                            || cause.getMessage().equals("该信用记录不可申诉"));
                }
            }
            assertEquals(1, success);
        }
        assertEquals(0, queryInt("SELECT can_appeal FROM credit_record WHERE id=8"));
        assertEquals(1, queryInt("SELECT COUNT(*) FROM credit_appeal"));
    }

    @Test
    void concurrentApprovalRestoresCreditOnce() throws Exception {
        insertUser("2024091204005", "用户", "普通用户", 95);
        insertUser("2024091204007", "管理员", "管理员", 100);
        insertRecord(8, "2024091204005", -5, 95, 0);
        insertAppeal(1, 8, "2024091204005");
        try (ExecutorService executor = Executors.newFixedThreadPool(8)) {
            List<Future<?>> tasks = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                tasks.add(executor.submit(() -> {
                    login("2024091204007");
                    return transactions.execute(status -> appealService.review(1L, review(true)));
                }));
            }
            int success = 0;
            for (Future<?> task : tasks) {
                try {
                    task.get();
                    success++;
                } catch (ExecutionException exception) {
                    assertEquals("该申诉已处理", ((BusinessException) exception.getCause()).getMessage());
                }
            }
            assertEquals(1, success);
        }
        assertEquals(100, queryInt("SELECT credit_score FROM `user` WHERE person_id='2024091204005'"));
        assertEquals(1, queryInt("SELECT COUNT(*) FROM credit_record WHERE change_type='增加'"));
        assertEquals("APPROVED", queryString("SELECT status FROM credit_appeal WHERE id=1"));
    }

    @Test
    void notificationFailureRollsBackApproval() {
        insertUser("2024091204005", "用户", "普通用户", 90);
        insertUser("2024091204007", "管理员", "管理员", 100);
        insertRecord(8, "2024091204005", -10, 90, 0);
        insertAppeal(1, 8, "2024091204005");
        doThrow(new IllegalStateException("notify down")).when(notificationService)
                .create(any(), any(), any(), any(), anyLong(), any());
        login("2024091204007");

        assertThrows(IllegalStateException.class, () -> transactions.executeWithoutResult(status ->
                appealService.review(1L, review(true))));

        assertEquals(90, queryInt("SELECT credit_score FROM `user` WHERE person_id='2024091204005'"));
        assertEquals("PENDING", queryString("SELECT status FROM credit_appeal WHERE id=1"));
        assertEquals(1, queryInt("SELECT COUNT(*) FROM credit_record"));
    }

    private CreditAppealCreateRequest appealRequest() {
        CreditAppealCreateRequest request = new CreditAppealCreateRequest();
        request.setCreditRecordId(8L);
        request.setReason("实际已到场");
        return request;
    }

    private CreditAppealReviewRequest review(boolean approved) {
        CreditAppealReviewRequest request = new CreditAppealReviewRequest();
        request.setApproved(approved);
        request.setRemark("审核通过");
        return request;
    }

    private void login(String personId) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(personId, null));
    }

    private void insertUser(String personId, String name, String role, int score) {
        execute("INSERT INTO `user`(person_id, real_name, role, credit_score) VALUES ('"
                + personId + "', '" + name + "', '" + role + "', " + score + ")");
    }

    private void insertRecord(long id, String personId, int delta, int current, int canAppeal) {
        execute("INSERT INTO credit_record(id, person_id, change_type, change_score, current_score, reason, can_appeal) VALUES ("
                + id + ", '" + personId + "', '扣除', " + delta + ", " + current + ", '预约爽约', " + canAppeal + ")");
    }

    private void insertAppeal(long id, long recordId, String personId) {
        execute("INSERT INTO credit_appeal(id, credit_record_id, person_id, appeal_reason, status) VALUES ("
                + id + ", " + recordId + ", '" + personId + "', '实际已到场', 'PENDING')");
    }

    private void execute(String sql) {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private int queryInt(String sql) {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            result.next();
            return result.getInt(1);
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private String queryString(String sql) {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(sql)) {
            result.next();
            return result.getString(1);
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private void createSchema() throws Exception {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("DROP TABLE IF EXISTS credit_appeal");
            statement.execute("DROP TABLE IF EXISTS credit_record");
            statement.execute("DROP TABLE IF EXISTS admin_audit_log");
            statement.execute("DROP TABLE IF EXISTS `user`");
            statement.execute("""
                    CREATE TABLE `user` (
                        id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                        person_id VARCHAR(13) NOT NULL UNIQUE,
                        real_name VARCHAR(20),
                        role VARCHAR(20),
                        credit_score INT NOT NULL DEFAULT 100
                    ) ENGINE=InnoDB
                    """);
            statement.execute("""
                    CREATE TABLE credit_record (
                        id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                        person_id VARCHAR(13) NOT NULL,
                        change_type VARCHAR(10) NOT NULL,
                        change_score INT NOT NULL,
                        current_score INT NOT NULL,
                        reason VARCHAR(200) NOT NULL,
                        can_appeal TINYINT DEFAULT 0,
                        create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
                    ) ENGINE=InnoDB
                    """);
            statement.execute("""
                    CREATE TABLE credit_appeal (
                        id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                        credit_record_id BIGINT NOT NULL,
                        person_id VARCHAR(13) NOT NULL,
                        appeal_reason VARCHAR(500) NOT NULL,
                        status VARCHAR(20) NOT NULL,
                        reviewer_person_id VARCHAR(13),
                        review_remark VARCHAR(500),
                        restore_credit_record_id BIGINT,
                        create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        review_time DATETIME,
                        UNIQUE KEY uk_credit_appeal_record (credit_record_id)
                    ) ENGINE=InnoDB
                    """);
            statement.execute("""
                    CREATE TABLE admin_audit_log (
                        id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                        operator_person_id VARCHAR(13) NOT NULL,
                        operator_name VARCHAR(20),
                        action VARCHAR(50) NOT NULL,
                        target_type VARCHAR(30) NOT NULL,
                        target_id VARCHAR(50),
                        detail VARCHAR(1000),
                        create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
                    ) ENGINE=InnoDB
                    """);
        }
    }
}
