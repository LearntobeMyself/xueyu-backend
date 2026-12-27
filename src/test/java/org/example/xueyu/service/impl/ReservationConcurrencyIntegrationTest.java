package org.example.xueyu.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers(disabledWithoutDocker = true)
@SuppressWarnings("resource") // Testcontainers JUnit 扩展负责关闭静态容器
class ReservationConcurrencyIntegrationTest {

    private static final int REQUEST_COUNT = 200;
    private static final Semaphore CONNECTION_POOL = new Semaphore(20);

    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("xueyu_test")
            .withUsername("xueyu")
            .withPassword("xueyu");

    @BeforeEach
    void setUpSchema() throws Exception {
        try (Connection connection = openConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("DROP TABLE IF EXISTS reservation");
            statement.execute("DROP TABLE IF EXISTS seat");
            statement.execute("""
                CREATE TABLE seat (
                    id INT NOT NULL PRIMARY KEY,
                    seat_code VARCHAR(20),
                    room_id INT,
                    seat_type VARCHAR(20),
                    status TINYINT,
                    has_power TINYINT,
                    has_window TINYINT
                ) ENGINE=InnoDB
                """);
            statement.execute("""
                CREATE TABLE reservation (
                    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                    seat_id INT NOT NULL,
                    reserve_date DATE NOT NULL,
                    start_time TIME NOT NULL,
                    end_time TIME NOT NULL,
                    status VARCHAR(20) NOT NULL
                ) ENGINE=InnoDB
                """);
            statement.execute("INSERT INTO seat(id, seat_code, status) VALUES (101, 'A-01', 1)");
        }
    }

    @Test
    void expiredUncheckedReservationIsSelectedOnce() throws Exception {
        try (Connection connection = openConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("ALTER TABLE reservation ADD COLUMN check_in_time DATETIME NULL");
            statement.execute("""
                INSERT INTO reservation(seat_id, reserve_date, start_time, end_time, status, check_in_time) VALUES
                (101, DATE_SUB(CURDATE(), INTERVAL 1 DAY), '08:00:00', '09:00:00', '未开始', NULL),
                (101, DATE_ADD(CURDATE(), INTERVAL 1 DAY), '08:00:00', '09:00:00', '未开始', NULL),
                (101, DATE_SUB(CURDATE(), INTERVAL 1 DAY), '10:00:00', '11:00:00', '未开始', NOW()),
                (101, DATE_SUB(CURDATE(), INTERVAL 1 DAY), '12:00:00', '13:00:00', '已取消', NULL)
                """);
            long dueId;
            try (ResultSet due = statement.executeQuery("""
                    SELECT id FROM reservation
                    WHERE status = '未开始'
                      AND check_in_time IS NULL
                      AND TIMESTAMP(reserve_date, end_time) < NOW()
                    """)) {
                assertTrue(due.next());
                dueId = due.getLong(1);
                assertFalse(due.next());
            }
            try (PreparedStatement update = connection.prepareStatement("""
                    UPDATE reservation SET status = '已爽约'
                    WHERE id = ? AND status = '未开始' AND check_in_time IS NULL
                    """)) {
                update.setLong(1, dueId);
                assertEquals(1, update.executeUpdate());
                assertEquals(0, update.executeUpdate());
            }
        }
    }

    @Test
    void twoHundredConcurrentRequestsCreateOnlyOneOverlappingReservation() throws Exception {
        CountDownLatch ready = new CountDownLatch(REQUEST_COUNT);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>(REQUEST_COUNT);

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < REQUEST_COUNT; i++) {
                results.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    return tryInsertReservation();
                }));
            }

            boolean allRequestsReady = ready.await(10, TimeUnit.SECONDS);
            start.countDown();
            assertTrue(allRequestsReady);

            long successCount = 0;
            for (Future<Boolean> result : results) {
                if (Boolean.TRUE.equals(result.get(30, TimeUnit.SECONDS))) {
                    successCount++;
                }
            }
            assertEquals(1, successCount);
        }

        try (Connection connection = openConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT COUNT(*) FROM reservation WHERE seat_id = 101")) {
            assertTrue(result.next());
            assertEquals(1, result.getInt(1));
        }
    }

    private boolean tryInsertReservation() throws Exception {
        CONNECTION_POOL.acquire();
        try (Connection connection = openConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement lock = connection.prepareStatement(
                        "SELECT * FROM seat WHERE id = ? FOR UPDATE")) {
                    lock.setInt(1, 101);
                    try (ResultSet ignored = lock.executeQuery()) {
                        assertTrue(ignored.next());
                    }
                }

                boolean conflict;
                try (PreparedStatement query = connection.prepareStatement("""
                        SELECT id FROM reservation
                        WHERE seat_id = ?
                          AND reserve_date = ?
                          AND status NOT IN ('已取消', '已爽约')
                          AND ? < end_time
                          AND ? > start_time
                        """)) {
                    query.setInt(1, 101);
                    query.setDate(2, Date.valueOf(LocalDate.now()));
                    query.setString(3, "13:00:00");
                    query.setString(4, "14:00:00");
                    try (ResultSet result = query.executeQuery()) {
                        conflict = result.next();
                    }
                }
                if (conflict) {
                    connection.commit();
                    return false;
                }

                try (PreparedStatement insert = connection.prepareStatement("""
                        INSERT INTO reservation(seat_id, reserve_date, start_time, end_time, status)
                        VALUES (?, ?, '13:00:00', '14:00:00', '未开始')
                        """)) {
                    insert.setInt(1, 101);
                    insert.setDate(2, Date.valueOf(LocalDate.now()));
                    insert.executeUpdate();
                }
                connection.commit();
                return true;
            } catch (Exception exception) {
                connection.rollback();
                throw exception;
            }
        } finally {
            CONNECTION_POOL.release();
        }
    }

    private Connection openConnection() throws Exception {
        return java.sql.DriverManager.getConnection(
                MYSQL.getJdbcUrl(), MYSQL.getUsername(), MYSQL.getPassword());
    }
}
