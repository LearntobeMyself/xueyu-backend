package org.example.xueyu.model.dto.kafka;

import lombok.Data;
import org.example.xueyu.model.dto.response.ai.RecommendResponse;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * 座位推荐结果消息（Python → Java）
 * Topic: seat-recommend-result
 */
@Data
public class RecommendResult implements Serializable {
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
     * 推荐座位列表
     */
    private List<RecommendResponse> recommendations;
    
    /**
     * 计算完成时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime calculateTime;
    
    /**
     * 计算耗时（毫秒）
     */
    private Long calculateDuration;
}
