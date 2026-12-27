package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.config.GlobalConfig;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.ibatis.session.SqlSessionFactory;
import org.example.xueyu.config.MyMetaObjectHandler;
import org.example.xueyu.mapper.NotificationMapper;
import org.junit.jupiter.api.AfterEach;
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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Testcontainers(disabledWithoutDocker = true)
@SuppressWarnings("resource")
class NotificationIntegrationTest {

    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("xueyu_notification_test")
            .withUsername("xueyu")
            .withPassword("xueyu");

    private DataSource dataSource;
    private TransactionTemplate transactions;
    private NotificationServiceImpl service;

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
        configuration.setMapUnderscoreToCamelCase(true);
        configuration.addMapper(NotificationMapper.class);
        factoryBean.setConfiguration(configuration);
        GlobalConfig globalConfig = new GlobalConfig();
        globalConfig.setMetaObjectHandler(new MyMetaObjectHandler());
        factoryBean.setGlobalConfig(globalConfig);
        factoryBean.afterPropertiesSet();
        SqlSessionFactory sessionFactory = factoryBean.getObject();
        SqlSessionTemplate sessions = new SqlSessionTemplate(sessionFactory);

        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        service = new NotificationServiceImpl();
        ReflectionTestUtils.setField(service, "notificationMapper", sessions.getMapper(NotificationMapper.class));
        ReflectionTestUtils.setField(service, "objectMapper", objectMapper);
        createSchema(dataSource);
        WebSocketServer.resetRegistry();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        WebSocketServer.resetRegistry();
    }

    @Test
    void concurrentSameBizKeyInsertsOneRow() throws Exception {
        try (ExecutorService executor = Executors.newFixedThreadPool(8)) {
            List<Future<?>> tasks = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                tasks.add(executor.submit(() -> transactions.executeWithoutResult(status ->
                        service.create("2024091204005", "RESERVE_RISK", "风险", "请签到", 8L,
                                "RESERVE_RISK:8:2024091204005"))));
            }
            for (Future<?> task : tasks) {
                task.get();
            }
        }

        assertEquals(1, count("SELECT COUNT(*) FROM notification WHERE biz_key='RESERVE_RISK:8:2024091204005'"));
    }

    @Test
    void differentBizKeysAndHistoricalNullKeysAreKept() {
        transactions.executeWithoutResult(status -> {
            service.create("2024091204005", "SYSTEM", "普通1", "内容", null, null);
            service.create("2024091204005", "SYSTEM", "普通2", "内容", null, null);
            service.create("2024091204005", "CREDIT", "信用", "扣分", 1L, "CREDIT_RECORD:1:2024091204005");
            service.create("2024091204005", "MEDAL", "勋章", "发放", 2L, "MEDAL_ASSIGNMENT:2:2024091204005");
        });

        assertEquals(2, count("SELECT COUNT(*) FROM notification WHERE biz_key IS NULL"));
        assertEquals(2, count("SELECT COUNT(*) FROM notification WHERE biz_key IS NOT NULL"));
        assertEquals(1, count("""
                SELECT COUNT(*) FROM information_schema.statistics
                WHERE table_schema = DATABASE() AND table_name = 'notification'
                  AND index_name = 'uk_notification_biz_key'
                """));
    }

    @Test
    void unreadCountIncludesRowsBeyondTheReminderList() {
        transactions.executeWithoutResult(status -> {
            for (int i = 0; i < 51; i++) {
                service.create("2024091204005", "SYSTEM", "提醒" + i, "内容", null, null);
            }
        });
        login("2024091204005");

        assertEquals(51, service.unreadCount());
        assertEquals(50, service.unreadList().size());

        service.markRead(service.unreadList().get(0).getNotificationId());

        assertEquals(50, service.unreadCount());
    }

    private void createSchema(DataSource dataSource) throws Exception {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            statement.execute("DROP TABLE IF EXISTS notification");
            statement.execute("""
                    CREATE TABLE notification (
                        id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                        person_id VARCHAR(13) NOT NULL,
                        type VARCHAR(30) NOT NULL,
                        title VARCHAR(100) NOT NULL,
                        content VARCHAR(500) NOT NULL,
                        related_id BIGINT NULL,
                        is_read TINYINT NOT NULL DEFAULT 0,
                        biz_key VARCHAR(120) NULL,
                        create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        UNIQUE KEY uk_notification_biz_key (biz_key),
                        KEY idx_person_read (person_id, is_read)
                    ) ENGINE=InnoDB
                    """);
        }
    }

    private int count(String sql) {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            resultSet.next();
            return resultSet.getInt(1);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private void login(String personId) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(personId, null));
    }
}
