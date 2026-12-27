package org.example.xueyu.service.impl;

import jakarta.websocket.RemoteEndpoint;
import jakarta.websocket.Session;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WebSocketServerTest {

    @AfterEach
    void tearDown() {
        WebSocketServer.resetRegistry();
    }

    @Test
    void bothSessionsOfTheSameUserReceiveTheMessage() throws Exception {
        RemoteEndpoint.Basic firstRemote = mock(RemoteEndpoint.Basic.class);
        RemoteEndpoint.Basic secondRemote = mock(RemoteEndpoint.Basic.class);
        Session first = open("2024091204005", "tab-1", firstRemote);
        Session second = open("2024091204005", "tab-2", secondRemote);

        WebSocketServer.sendMessageToUser("2024091204005", "hello");

        verify(firstRemote).sendText("hello");
        verify(secondRemote).sendText("hello");
        assertEquals(1, WebSocketServer.onlineUserCount());
        assertEquals(2, WebSocketServer.connectionCount());
        assertTrue(first.isOpen());
        assertTrue(second.isOpen());
    }

    @Test
    void closingOneSessionKeepsTheOther() throws Exception {
        RemoteEndpoint.Basic firstRemote = mock(RemoteEndpoint.Basic.class);
        RemoteEndpoint.Basic secondRemote = mock(RemoteEndpoint.Basic.class);
        Session first = open("2024091204005", "tab-1", firstRemote);
        open("2024091204005", "tab-2", secondRemote);

        new WebSocketServer().onClose(first);
        WebSocketServer.sendMessageToUser("2024091204005", "still-here");

        verify(firstRemote, times(0)).sendText("still-here");
        verify(secondRemote).sendText("still-here");
        assertEquals(1, WebSocketServer.connectionCount());
    }

    @Test
    void laterConnectionDoesNotReplaceTheEarlierOne() throws Exception {
        RemoteEndpoint.Basic firstRemote = mock(RemoteEndpoint.Basic.class);
        RemoteEndpoint.Basic secondRemote = mock(RemoteEndpoint.Basic.class);
        open("2024091204005", "phone", firstRemote);
        open("2024091204005", "laptop", secondRemote);

        WebSocketServer.sendMessageToUser("2024091204005", "both");

        verify(firstRemote).sendText("both");
        verify(secondRemote).sendText("both");
    }

    @Test
    void heartbeatFailureRemovesOnlyTheBrokenSession() throws Exception {
        RemoteEndpoint.Basic healthy = mock(RemoteEndpoint.Basic.class);
        RemoteEndpoint.Basic broken = mock(RemoteEndpoint.Basic.class);
        doThrow(new IOException("timeout")).when(broken).sendPong(any(ByteBuffer.class));
        open("2024091204005", "healthy", healthy);
        Session brokenSession = open("2024091204005", "broken", broken);
        when(brokenSession.isOpen()).thenReturn(true, true, false);

        new WebSocketServer().heartBeatCheck();
        WebSocketServer.sendMessageToUser("2024091204005", "after-heartbeat");

        verify(healthy).sendText("after-heartbeat");
        verify(broken, times(0)).sendText("after-heartbeat");
        assertEquals(1, WebSocketServer.connectionCount());
    }

    @Test
    void sendFailureRemovesOnlyThatSession() throws Exception {
        RemoteEndpoint.Basic healthy = mock(RemoteEndpoint.Basic.class);
        RemoteEndpoint.Basic broken = mock(RemoteEndpoint.Basic.class);
        doThrow(new IOException("reset")).when(broken).sendText("fanout");
        open("2024091204005", "healthy", healthy);
        open("2024091204005", "broken", broken);

        WebSocketServer.sendMessageToUser("2024091204005", "fanout");
        WebSocketServer.sendMessageToUser("2024091204005", "next");

        verify(healthy).sendText("next");
        verify(broken, times(0)).sendText("next");
    }

    @Test
    void broadcastReachesDifferentUsers() throws Exception {
        RemoteEndpoint.Basic first = mock(RemoteEndpoint.Basic.class);
        RemoteEndpoint.Basic second = mock(RemoteEndpoint.Basic.class);
        open("2024091204005", "a", first);
        open("2024091204006", "b", second);

        WebSocketServer.sendMessageToAll("notice");

        verify(first).sendText("notice");
        verify(second).sendText("notice");
        assertEquals(2, WebSocketServer.onlineUserCount());
    }

    @Test
    void concurrentSendsToOneSessionStaySerialized() throws Exception {
        RemoteEndpoint.Basic remote = mock(RemoteEndpoint.Basic.class);
        AtomicInteger inFlight = new AtomicInteger();
        List<Integer> peaks = Collections.synchronizedList(new ArrayList<>());
        doAnswer(invocation -> {
            int current = inFlight.incrementAndGet();
            peaks.add(current);
            Thread.sleep(30);
            inFlight.decrementAndGet();
            return null;
        }).when(remote).sendText(any());
        open("2024091204005", "only", remote);
        CountDownLatch start = new CountDownLatch(1);

        Thread first = new Thread(() -> {
            await(start);
            WebSocketServer.sendMessageToUser("2024091204005", "one");
        });
        Thread second = new Thread(() -> {
            await(start);
            WebSocketServer.sendMessageToUser("2024091204005", "two");
        });
        first.start();
        second.start();
        start.countDown();
        first.join();
        second.join();

        assertTrue(peaks.stream().allMatch(peak -> peak == 1));
        assertEquals(1, WebSocketServer.connectionCount());
    }

    private Session open(String personId, String sessionId, RemoteEndpoint.Basic remote) {
        Session session = mock(Session.class);
        ConcurrentHashMap<String, Object> properties = new ConcurrentHashMap<>();
        properties.put("personId", personId);
        when(session.getId()).thenReturn(sessionId);
        when(session.isOpen()).thenReturn(true);
        when(session.getUserProperties()).thenReturn(properties);
        when(session.getBasicRemote()).thenReturn(remote);
        new WebSocketServer().onOpen(session);
        return session;
    }

    private void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(ex);
        }
    }
}
