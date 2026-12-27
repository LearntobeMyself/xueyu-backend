package org.example.xueyu.model.dto.kafka;

import lombok.Data;
import java.io.Serializable;

/**
 * 座位推荐请求消息（Java → Python）
 * Topic: seat-recommend-request
 */
@Data
public class RecommendRequest implements Serializable {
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
     * 预约日期（YYYY-MM-DD），不传则默认为今天
     */
    private String reserveDate;
    
    /**
     * 预约时段（HH:mm-HH:mm），用于判断高峰时段
     */
    private String reserveTime;
    
    /**
     * 指定自习室ID，null表示全校区推荐
     */
    private Integer roomId;
    
    /**
     * 推荐数量，默认5，最大10
     */
    private Integer recommendCount;
    
    /**
     * 请求时间戳（毫秒）
     */
    private Long timestamp;
}
