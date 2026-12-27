package org.example.xueyu.model.dto.kafka;

import lombok.Data;
import java.io.Serializable;

/**
 * 待办建议结果消息（Python → Java）
 * Topic: todo-suggestion-result
 */
@Data
public class TodoSuggestionResult implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 请求唯一标识，与请求对应
     */
    private String requestId;

    /**
     * 用户ID（与请求对应）
     */
    private Long userId;
    
    /**
     * AI生成的学习建议（纯文本，可包含换行符\n）
     */
    private String suggestion;
    
    /**
     * 响应时间戳（毫秒）
     */
    private Long timestamp;
}
