package org.example.xueyu.service.impl;

import jakarta.websocket.*;
import jakarta.websocket.server.ServerEndpoint;
import org.example.xueyu.config.WebSocketMetadataConfigurator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@Component
// 握手只接受一次性票据，身份由 WebSocketMetadataConfigurator 写入 personId
@ServerEndpoint(value = "/websocket", configurator = WebSocketMetadataConfigurator.class)
public class WebSocketServer {

    private static final Logger log = LoggerFactory.getLogger(WebSocketServer.class);
    private static final String SEND_LOCK = "xueyu.sendLock";

    /**
     * personId -> sessionId -> Session。同一用户的多个标签页或设备各自保留连接。
     */
    private static final ConcurrentHashMap<String, ConcurrentHashMap<String, Session>> sessionMap = new ConcurrentHashMap<>();

    @OnOpen
    public void onOpen(Session session) {
        String personId = personId(session);
        if (personId == null) {
            log.warn("未授权的连接尝试，已强制关闭");
            closeSession(session, "Authentication Failed");
            return;
        }
        sessionMap.computeIfAbsent(personId, key -> new ConcurrentHashMap<>()).put(session.getId(), session);
        log.info("用户 [{}] 连接成功。当前在线用户数: {}，连接数: {}", personId, onlineUserCount(), connectionCount());
    }

    @OnMessage
    public void onMessage(String message, Session session) {
        if ("PING".equalsIgnoreCase(message)) {
            sendText(personId(session), session, "PONG");
            return;
        }
        log.info("收到来自用户 [{}] 的消息: {}", personId(session), message);
    }

    /**
     * 主动心跳检测：每 40 秒执行一次。
     * 只清理探测失败的那一条连接，不影响同一用户的其他端。
     */
    @Scheduled(fixedRate = 40000)
    public void heartBeatCheck() {
        if (sessionMap.isEmpty()) {
            return;
        }
        log.debug("开始心跳探测，当前在线用户数: {}，连接数: {}", onlineUserCount(), connectionCount());
        for (SessionBinding binding : snapshot()) {
            if (!binding.session().isOpen()) {
                removeSession(binding.personId(), binding.sessionId());
                continue;
            }
            synchronized (sendLock(binding.session())) {
                try {
                    binding.session().getBasicRemote().sendPong(ByteBuffer.allocate(0));
                } catch (IOException e) {
                    log.error("用户 [{}] 的连接 [{}] 心跳探测失败，正在移除该连接", binding.personId(), binding.sessionId());
                    removeSession(binding.personId(), binding.sessionId());
                    closeSession(binding.session(), "Heartbeat Timeout");
                }
            }
        }
    }

    @OnClose
    public void onClose(Session session) {
        String personId = personId(session);
        if (personId != null && session.getId() != null) {
            removeSession(personId, session.getId());
            log.info("用户 [{}] 断开连接 [{}]。剩余在线用户数: {}，连接数: {}",
                    personId, session.getId(), onlineUserCount(), connectionCount());
        }
    }

    @OnError
    public void onError(Session session, Throwable error) {
        log.error("WebSocket 错误 (用户: {}): {}", personId(session), error.getMessage());
    }

    public static void sendMessageToUser(String personId, String message) {
        ConcurrentHashMap<String, Session> sessions = sessionMap.get(personId);
        if (sessions == null || sessions.isEmpty()) {
            log.warn("用户 [{}] 不在线，无法发送消息", personId);
            return;
        }
        for (Session session : List.copyOf(sessions.values())) {
            sendText(personId, session, message);
        }
    }

    public static void sendMessageToAll(String message) {
        for (SessionBinding binding : snapshot()) {
            sendText(binding.personId(), binding.session(), message);
        }
    }

    static void resetRegistry() {
        sessionMap.clear();
    }

    static int onlineUserCount() {
        return sessionMap.size();
    }

    static int connectionCount() {
        return sessionMap.values().stream().mapToInt(ConcurrentHashMap::size).sum();
    }

    private static void sendText(String personId, Session session, String message) {
        if (session == null) {
            return;
        }
        synchronized (sendLock(session)) {
            if (!session.isOpen()) {
                removeSession(personId, session.getId());
                return;
            }
            try {
                session.getBasicRemote().sendText(message);
            } catch (IOException e) {
                log.error("给用户 [{}] 的连接 [{}] 推送消息失败", personId, session.getId(), e);
                removeSession(personId, session.getId());
            }
        }
    }

    private static void removeSession(String personId, String sessionId) {
        if (personId == null || sessionId == null) {
            return;
        }
        ConcurrentHashMap<String, Session> sessions = sessionMap.get(personId);
        if (sessions == null) {
            return;
        }
        sessions.remove(sessionId);
        if (sessions.isEmpty()) {
            sessionMap.remove(personId, sessions);
        }
    }

    private static Object sendLock(Session session) {
        return session.getUserProperties().computeIfAbsent(SEND_LOCK, key -> new Object());
    }

    private static String personId(Session session) {
        if (session == null || session.getUserProperties() == null) {
            return null;
        }
        return (String) session.getUserProperties().get("personId");
    }

    private static void closeSession(Session session, String reason) {
        try {
            if (session.isOpen()) {
                session.close(new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY, reason));
            }
        } catch (IOException e) {
            log.error("关闭 Session 异常", e);
        }
    }

    private static List<SessionBinding> snapshot() {
        List<SessionBinding> bindings = new ArrayList<>();
        sessionMap.forEach((personId, sessions) -> sessions.forEach((sessionId, session) ->
                bindings.add(new SessionBinding(personId, sessionId, session))));
        return bindings;
    }

    private record SessionBinding(String personId, String sessionId, Session session) {
    }
}
