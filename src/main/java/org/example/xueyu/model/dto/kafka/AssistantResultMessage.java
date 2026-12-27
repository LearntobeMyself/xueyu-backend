package org.example.xueyu.model.dto.kafka;

import lombok.Data;
import java.io.Serializable;

/**
 * AI助理结果消息（Python → Java）
 * Topic: ai-assistant-result
 */
@Data
public class AssistantResultMessage implements Serializable {
    private static final long serialVersionUID = 1L;
    
    /**
     * 请求ID（与请求对应）
     */
    private String requestId;
    
    /**
     * 用户ID（与请求对应）
     */
    private Long userId;
    
    /**
     * AI回答（纯文本，可包含换行符\n）
     */
    private String answer;

    /**
     * 待确认写操作意图。有值时由 Java 落草稿，不由 ML 执行。
     */
    private AgentActionIntent pendingIntent;
    
    /**
     * 响应时间戳（毫秒）
     */
    private Long timestamp;
}
