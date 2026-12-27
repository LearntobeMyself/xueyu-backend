package org.example.xueyu.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.xueyu.common.constant.MessageConstant;
import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.common.result.ApiResult;
import org.example.xueyu.common.result.ResultCode;
import org.example.xueyu.model.dto.response.websocket.WebSocketTicketResponse;
import org.example.xueyu.service.impl.WebSocketTicketService;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/websocket")
@Tag(name = "WebSocket", description = "实时连接票据")
public class WebSocketTicketController {

    private final WebSocketTicketService webSocketTicketService;

    public WebSocketTicketController(WebSocketTicketService webSocketTicketService) {
        this.webSocketTicketService = webSocketTicketService;
    }

    @PostMapping("/ticket")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "换取 WebSocket 票据", description = "携带访问令牌换取一次性握手票据，60 秒内有效")
    public ApiResult<WebSocketTicketResponse> issueTicket() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof String personId) || personId.isBlank()) {
            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), ResultCode.UNAUTHORIZED.getMessage());
        }
        WebSocketTicketService.IssuedTicket issued = webSocketTicketService.issue(personId);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS,
                WebSocketTicketResponse.from(issued.ticket(), issued.expiresIn()));
    }
}
