package org.example.xueyu.service.impl;

import jakarta.websocket.HandshakeResponse;
import jakarta.websocket.server.HandshakeRequest;
import jakarta.websocket.server.ServerEndpointConfig;
import org.example.xueyu.config.WebSocketMetadataConfigurator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WebSocketTicketServiceTest {

    private StringRedisTemplate redis;
    private ValueOperations<String, String> values;
    private WebSocketTicketService service;

    @BeforeEach
    void setUp() {
        redis = mock(StringRedisTemplate.class);
        values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        service = new WebSocketTicketService(redis);
        service.registerForNonSpringCallers();
    }

    @Test
    void issueStoresPersonIdWithOneMinuteTtl() {
        WebSocketTicketService.IssuedTicket issued = service.issue("2024091204005");

        assertTrue(issued.ticket() != null && !issued.ticket().isBlank());
        assertEquals(60L, issued.expiresIn());
        verify(values).set(WebSocketTicketService.KEY_PREFIX + issued.ticket(),
                "2024091204005", 60L, TimeUnit.SECONDS);
    }

    @Test
    void blankPersonIdIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.issue(" "));
    }

    @Test
    void consumeReturnsPersonIdOnce() {
        when(values.getAndDelete(WebSocketTicketService.KEY_PREFIX + "abc")).thenReturn("2024091204005", null);

        assertEquals("2024091204005", service.consume("abc"));
        assertNull(service.consume("abc"));
        assertNull(service.consume(" "));
    }

    @Test
    void handshakeBindsPersonIdFromTicketOnly() {
        when(values.getAndDelete(anyString())).thenReturn("2024091204005");
        Map<String, Object> properties = new HashMap<>();
        ServerEndpointConfig config = mock(ServerEndpointConfig.class);
        when(config.getUserProperties()).thenReturn(properties);

        new WebSocketMetadataConfigurator().modifyHandshake(
                config, handshake(Map.of("ticket", List.of("abc"))), mock(HandshakeResponse.class));

        assertEquals("2024091204005", properties.get("personId"));
    }

    @Test
    void handshakeIgnoresAccessToken() {
        Map<String, Object> properties = new HashMap<>();
        ServerEndpointConfig config = mock(ServerEndpointConfig.class);
        when(config.getUserProperties()).thenReturn(properties);

        new WebSocketMetadataConfigurator().modifyHandshake(
                config,
                handshake(Map.of("token", List.of("eyJhbGciOiJIUzI1NiJ9.access"))),
                mock(HandshakeResponse.class));

        assertNull(properties.get("personId"));
    }

    private static HandshakeRequest handshake(Map<String, List<String>> parameters) {
        HandshakeRequest request = mock(HandshakeRequest.class);
        when(request.getParameterMap()).thenReturn(parameters);
        return request;
    }
}
