package org.example.xueyu.model.dto.kafka;

import lombok.Data;
import java.io.Serializable;

/**
 * AI助理请求消息（Java → Python）
 * Topic: ai-assistant-request
 */
@Data
public class AssistantRequestMessage implements Serializable {
    private static final long serialVersionUID = 1L;
    
    /**
     * 请求唯一标识（UUID格式）
     */
    private String requestId;
    
    /**
     * 用户ID（用于个性化，可选）
     */
    private Long userId;
    
    /**
     * 用户问题（最长2000字符）
     */
    private String question;

    /**
     * 会话ID，可选。不传时 ML 按用户维度共用会话。
     */
    private String sessionId;
    
    /**
     * 请求时间戳（毫秒）
     */
    private Long timestamp;
}
