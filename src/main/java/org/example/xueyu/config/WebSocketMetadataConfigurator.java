package org.example.xueyu.config;

import jakarta.websocket.HandshakeResponse;
import jakarta.websocket.server.HandshakeRequest;
import jakarta.websocket.server.ServerEndpointConfig;
import org.example.xueyu.service.impl.WebSocketTicketService;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;

public class WebSocketMetadataConfigurator extends ServerEndpointConfig.Configurator {

    @Override
    public void modifyHandshake(ServerEndpointConfig sec, HandshakeRequest request, HandshakeResponse response) {
        String ticket = firstParameter(request, "ticket");
        if (!StringUtils.hasText(ticket)) {
            return;
        }
        try {
            String personId = WebSocketTicketService.getInstance().consume(ticket);
            if (StringUtils.hasText(personId)) {
                sec.getUserProperties().put("personId", personId);
            }
        } catch (Exception ignored) {
            // 票据服务未就绪或 Redis 失败时不绑定用户，OnOpen 会关闭连接
        }
    }

    private static String firstParameter(HandshakeRequest request, String name) {
        Map<String, List<String>> params = request.getParameterMap();
        if (params == null || !params.containsKey(name) || params.get(name).isEmpty()) {
            return null;
        }
        return params.get(name).get(0);
    }
}
