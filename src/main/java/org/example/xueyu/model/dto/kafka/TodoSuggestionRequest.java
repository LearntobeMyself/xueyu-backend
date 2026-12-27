package org.example.xueyu.model.dto.kafka;

import lombok.Data;
import org.example.xueyu.model.entity.Todo;
import java.io.Serializable;
import java.util.List;

/**
 * 待办建议请求消息（Java → Python）
 * Topic: todo-suggestion-request
 */
@Data
public class TodoSuggestionRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 请求唯一标识（UUID格式）
     */
    private String requestId;

    /**
     * 用户ID
     */
    private Long userId;
    
    /**
     * 进行中的待办事项列表（至少1个）
     */
    private List<Todo> inProgressTodos;
    
    /**
     * 请求时间戳（毫秒）
     */
    private Long timestamp;
}
