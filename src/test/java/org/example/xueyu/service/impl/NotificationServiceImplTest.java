package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.websocket.RemoteEndpoint;
import jakarta.websocket.Session;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.example.xueyu.mapper.NotificationMapper;
import org.example.xueyu.model.entity.Notification;
import org.example.xueyu.service.NotificationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @Mock
    private NotificationMapper notificationMapper;

    private NotificationServiceImpl service;
    private RemoteEndpoint.Basic remote;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), Notification.class);
        service = new NotificationServiceImpl();
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        ReflectionTestUtils.setField(service, "notificationMapper", notificationMapper);
        ReflectionTestUtils.setField(service, "objectMapper", objectMapper);
        remote = mock(RemoteEndpoint.Basic.class);
        WebSocketServer.resetRegistry();
    }

    @AfterEach
    void tearDown() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
        SecurityContextHolder.clearContext();
        WebSocketServer.resetRegistry();
    }

    @Test
    void persistsBeforePushingWhenThereIsNoTransaction() throws Exception {
        when(notificationMapper.insert(any(Notification.class))).thenAnswer(invocation -> {
            Notification notification = invocation.getArgument(0);
            notification.setId(11L);
            return 1;
        });
        openSession("2024091204005", "browser-1");

        NotificationService.NotificationPublication publication = service.create(
                "2024091204005", "SYSTEM", "标题", "内容", 3L, null);

        assertTrue(publication.created());
        assertEquals(11L, publication.notificationId());
        verify(remote).sendText(org.mockito.ArgumentMatchers.contains("\"event\":\"NOTIFICATION\""));
        verify(remote).sendText(org.mockito.ArgumentMatchers.contains("\"notificationId\":11"));
    }

    @Test
    void waitsUntilCommitBeforePushing() throws Exception {
        when(notificationMapper.insert(any(Notification.class))).thenAnswer(invocation -> {
            invocation.<Notification>getArgument(0).setId(12L);
            return 1;
        });
        openSession("2024091204005", "browser-1");
        TransactionSynchronizationManager.initSynchronization();

        service.create("2024091204005", "SYSTEM", "标题", "内容", 3L, "SYSTEM:3:2024091204005");

        verify(remote, times(0)).sendText(anyString());
        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
        verify(remote).sendText(org.mockito.ArgumentMatchers.contains("\"event\":\"NOTIFICATION\""));
    }

    @Test
    void rollbackDoesNotPush() throws Exception {
        when(notificationMapper.insert(any(Notification.class))).thenReturn(1);
        openSession("2024091204005", "browser-1");
        TransactionSynchronizationManager.initSynchronization();

        service.create("2024091204005", "SYSTEM", "标题", "内容", 3L, null);
        TransactionSynchronizationManager.getSynchronizations()
                .forEach(sync -> sync.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));

        verify(remote, times(0)).sendText(anyString());
    }

    @Test
    void websocketFailureDoesNotUndoPersistence() {
        when(notificationMapper.insert(any(Notification.class))).thenAnswer(invocation -> {
            invocation.<Notification>getArgument(0).setId(13L);
            return 1;
        });
        try (var websocket = mockStatic(WebSocketServer.class)) {
            websocket.when(() -> WebSocketServer.sendMessageToUser(anyString(), anyString()))
                    .thenThrow(new RuntimeException("socket down"));

            assertDoesNotThrow(() -> service.create(
                    "2024091204005", "SYSTEM", "标题", "内容", 3L, null));
        }
        verify(notificationMapper).insert(any(Notification.class));
    }

    @Test
    void sameBizKeyCreatesAndPushesOnce() throws Exception {
        when(notificationMapper.insert(any(Notification.class))).thenAnswer(invocation -> {
            invocation.<Notification>getArgument(0).setId(14L);
            return 1;
        }).thenThrow(new DuplicateKeyException("duplicate biz key"));
        Notification existing = new Notification();
        existing.setId(14L);
        when(notificationMapper.selectOne(any())).thenReturn(existing);
        openSession("2024091204005", "browser-1");

        NotificationService.NotificationPublication first = service.create(
                "2024091204005", "RESERVE_RISK", "风险", "请签到", 8L, "RESERVE_RISK:8:2024091204005");
        NotificationService.NotificationPublication second = service.create(
                "2024091204005", "RESERVE_RISK", "风险", "请签到", 8L, "RESERVE_RISK:8:2024091204005");

        assertTrue(first.created());
        assertFalse(second.created());
        assertEquals(14L, second.notificationId());
        verify(remote, times(1)).sendText(anyString());
    }

    @Test
    void unreadCountIsIndependentOfTheReminderListLimit() {
        login("2024091204005");
        when(notificationMapper.selectCount(any())).thenReturn(80L);

        assertEquals(80L, service.unreadCount());
    }

    @Test
    void markReadMakesUnreadCountDrop() {
        login("2024091204005");
        Notification notification = new Notification();
        notification.setId(1L);
        notification.setPersonId("2024091204005");
        notification.setIsRead(0);
        when(notificationMapper.selectById(1L)).thenReturn(notification);
        when(notificationMapper.selectCount(any())).thenReturn(0L);

        service.markRead(1L);

        assertEquals(1, notification.getIsRead());
        assertEquals(0L, service.unreadCount());
    }

    private void openSession(String personId, String sessionId) {
        Session session = mock(Session.class);
        ConcurrentHashMap<String, Object> properties = new ConcurrentHashMap<>();
        properties.put("personId", personId);
        lenient().when(session.getId()).thenReturn(sessionId);
        lenient().when(session.isOpen()).thenReturn(true);
        lenient().when(session.getUserProperties()).thenReturn(properties);
        lenient().when(session.getBasicRemote()).thenReturn(remote);
        new WebSocketServer().onOpen(session);
    }

    private void login(String personId) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(personId, null));
    }
}
