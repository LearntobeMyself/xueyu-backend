package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("agent_action")
public class AgentAction {

    @TableId
    private String actionId;

    private String requestId;
    private String personId;
    private String sessionId;
    private String type;
    private String status;
    private String payload;
    private String summary;
    private String resultPayload;
    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;
    private LocalDateTime confirmedAt;
    private LocalDateTime cancelledAt;
    private LocalDateTime executedAt;
}
