package org.example.xueyu.model.dto.kafka;

import lombok.Data;

import java.io.Serializable;

/**
 * 爽约风险打分请求消息（Java → Python）
 * Topic: ml-noshow-score-request
 * 预约创建成功后异步触发，打分结果经 ml-noshow-score-result 返回，
 * 高风险时由 Java 侧发站内通知 + WebSocket 推送
 */
@Data
public class NoShowScoreRequestMessage implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 请求唯一标识（UUID格式）
     */
    private String requestId;

    /**
     * 预约ID
     */
    private Long reservationId;

    /**
     * 预约人
     */
    private String personId;

    /**
     * 请求时间戳（毫秒）
     */
    private Long timestamp;
}
