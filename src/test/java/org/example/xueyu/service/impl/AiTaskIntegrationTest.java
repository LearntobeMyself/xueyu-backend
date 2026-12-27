package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import org.apache.ibatis.session.SqlSessionFactory;
import org.example.xueyu.mapper.AiTaskMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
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

@Testcontainers(disabledWithoutDocker = true)
@SuppressWarnings("resource")
class AiTaskIntegrationTest {

    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("xueyu_ai_task_test")
            .withUsername("xueyu")
            .withPassword("xueyu");

    private DataSource dataSource;
    private TransactionTemplate transactions;
    private AiTaskMapper mapper;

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
        configuration.addMapper(AiTaskMapper.class);
        factoryBean.setConfiguration(configuration);
        factoryBean.afterPropertiesSet();
        SqlSessionFactory sessionFactory = factoryBean.getObject();
        mapper = new SqlSessionTemplate(sessionFactory).getMapper(AiTaskMapper.class);
        createSchema();
    }

    @Test
    void concurrentDuplicateResultsCompleteOnlyOnce() throws Exception {
        insertTask("request-1", "2024091204005", "SEAT_RECOMMEND", "RUNNING");
        try (ExecutorService executor = Executors.newFixedThreadPool(8)) {
            List<Future<Integer>> results = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                results.add(executor.submit(() -> transactions.execute(status ->
                        mapper.completeSuccess(
                                "request-1", "2024091204005", "SEAT_RECOMMEND",
                                "{\"recommendations\":[]}", LocalDateTime.now()))));
            }
            int changed = 0;
            for (Future<Integer> result : results) {
                changed += result.get();
            }
            assertEquals(1, changed);
        }
        assertEquals("SUCCESS", queryString("SELECT status FROM ai_task WHERE request_id='request-1'"));
    }

    @Test
    void lateSendCallbackCannotOverwriteSuccess() {
        insertTask("request-2", "2024091204005", "AI_ASSISTANT", "RUNNING");
        mapper.completeSuccess(
                "request-2", "2024091204005", "AI_ASSISTANT", "{\"answer\":\"ok\"}", LocalDateTime.now());

        assertEquals(0, mapper.markRunning("request-2", LocalDateTime.now()));
        assertEquals(0, mapper.markFailed("request-2", "KAFKA_SEND_FAILED", LocalDateTime.now()));
        assertEquals("SUCCESS", queryString("SELECT status FROM ai_task WHERE request_id='request-2'"));
    }

    @Test
    void personAndTypeMustMatchWhenCompleting() {
        insertTask("request-3", "2024091204005", "TODO_SUGGESTION", "RUNNING");

        assertEquals(0, mapper.completeSuccess(
                "request-3", "2024091204006", "TODO_SUGGESTION", "{}", LocalDateTime.now()));
        assertEquals(0, mapper.completeSuccess(
                "request-3", "2024091204005", "SEAT_RECOMMEND", "{}", LocalDateTime.now()));
        assertEquals("RUNNING", queryString("SELECT status FROM ai_task WHERE request_id='request-3'"));
    }

    private void createSchema() throws Exception {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            statement.execute("DROP TABLE IF EXISTS ai_task");
            statement.execute("""
                    CREATE TABLE ai_task (
                        request_id VARCHAR(36) NOT NULL PRIMARY KEY,
                        person_id VARCHAR(13) NOT NULL,
                        session_id VARCHAR(64),
                        type VARCHAR(30) NOT NULL,
                        status VARCHAR(20) NOT NULL,
                        request_payload JSON,
                        result_payload JSON,
                        error_code VARCHAR(50),
                        retry_count INT NOT NULL DEFAULT 0,
                        created_at DATETIME NOT NULL,
                        started_at DATETIME,
                        finished_at DATETIME,
                        expires_at DATETIME NOT NULL,
                        KEY idx_ai_task_person_created (person_id, created_at),
                        KEY idx_ai_task_status_expires (status, expires_at)
                    ) ENGINE=InnoDB
                    """);
        }
    }

    private void insertTask(String requestId, String personId, String type, String status) {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    INSERT INTO ai_task(request_id, person_id, type, status, created_at, expires_at)
                    VALUES ('%s', '%s', '%s', '%s', NOW(), DATE_ADD(NOW(), INTERVAL 5 MINUTE))
                    """.formatted(requestId, personId, type, status));
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private String queryString(String sql) {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            resultSet.next();
            return resultSet.getString(1);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}
