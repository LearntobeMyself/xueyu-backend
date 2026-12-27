package org.example.xueyu.model.dto.response.websocket;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 建立 WebSocket 前换取的一次性票据。
 */
@Data
@Schema(description = "WebSocket 一次性票据")
public class WebSocketTicketResponse {

    @Schema(description = "握手票据，只能使用一次", example = "a8f93c0e")
    private String ticket;

    @Schema(description = "票据有效秒数", example = "60")
    private Long expiresIn;

    public static WebSocketTicketResponse from(String ticket, long expiresIn) {
        WebSocketTicketResponse response = new WebSocketTicketResponse();
        response.setTicket(ticket);
        response.setExpiresIn(expiresIn);
        return response;
    }
}
