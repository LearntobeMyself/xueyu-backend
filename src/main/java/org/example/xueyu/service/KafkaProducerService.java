package org.example.xueyu.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.example.xueyu.model.dto.kafka.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

/**
 * Kafka 消息生产者服务
 * 负责向 Python ML 服务发送请求
 */
@Slf4j
@Service
public class KafkaProducerService {

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;
    
    @Autowired
    private ObjectMapper objectMapper;

    /**
     * Topic 常量
     */
    private static final String TOPIC_SEAT_RECOMMEND_REQUEST = "seat-recommend-request";
    private static final String TOPIC_TODO_SUGGESTION_REQUEST = "todo-suggestion-request";
    private static final String TOPIC_AI_ASSISTANT_REQUEST = "ai-assistant-request";
    private static final String TOPIC_NOSHOW_SCORE_REQUEST = "ml-noshow-score-request";
    
    /**
     * 降级策略：最大重试次数
     */
    private static final int MAX_RETRY_COUNT = 3;
    
    /**
     * 降级策略：重试间隔（毫秒）
     */
    private static final long RETRY_INTERVAL_MS = 1000;

    /**
     * 发送座位推荐请求（带降级策略）
     *
     * @param request 请求消息
     * @return 发送结果
     */
    public CompletableFuture<SendResult<String, String>> sendSeatRecommendRequest(RecommendRequest request) {
        log.info("发送座位推荐请求 - RequestId: {}, UserId: {}, RoomId: {}",
                request.getRequestId(), request.getUserId(), request.getRoomId());
        
        String message = convertToJson(request);
        String requestId = request.getRequestId();
        
        return sendWithRetry(TOPIC_SEAT_RECOMMEND_REQUEST, requestId, message, MAX_RETRY_COUNT)
                .whenComplete((result, ex) -> {
                    if (ex == null) {
                        log.info("座位推荐请求发送成功 - Topic: {}, Partition: {}, Offset: {}",
                                result.getRecordMetadata().topic(),
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset());
                    } else {
                        log.error("座位推荐请求发送失败，已触发降级策略 - RequestId: {}", requestId, ex);
                        // 降级：缓存请求到 Redis，等待后续处理
                        cacheFailedRequest("seat_recommend:" + requestId, message);
                    }
                });
    }

    /**
     * 发送待办建议请求（带降级策略）
     *
     * @param request 请求消息
     * @return 发送结果
     */
    public CompletableFuture<SendResult<String, String>> sendTodoSuggestionRequest(TodoSuggestionRequest request) {
        log.info("发送待办建议请求 - UserId: {}, TodoCount: {}", 
                request.getUserId(), 
                request.getInProgressTodos().size());
        
        String message = convertToJson(request);
        String requestId = request.getRequestId();
        
        return sendWithRetry(TOPIC_TODO_SUGGESTION_REQUEST, requestId, message, MAX_RETRY_COUNT)
                .whenComplete((result, ex) -> {
                    if (ex == null) {
                        log.info("待办建议请求发送成功 - Topic: {}, Partition: {}, Offset: {}",
                                result.getRecordMetadata().topic(),
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset());
                    } else {
                        log.error("待办建议请求发送失败，已触发降级策略 - RequestId: {}", requestId, ex);
                        // 降级：缓存请求到 Redis
                        cacheFailedRequest("todo_suggestion:" + requestId, message);
                    }
                });
    }

    /**
     * 发送AI助理请求（带降级策略）
     *
     * @param request 请求消息
     * @return 发送结果
     */
    public CompletableFuture<SendResult<String, String>> sendAssistantRequest(AssistantRequestMessage request) {
        log.info("发送AI助理请求 - RequestId: {}, UserId: {}", request.getRequestId(), request.getUserId());
        
        String message = convertToJson(request);
        String requestId = request.getRequestId();
        
        return sendWithRetry(TOPIC_AI_ASSISTANT_REQUEST, requestId, message, MAX_RETRY_COUNT)
                .whenComplete((result, ex) -> {
                    if (ex == null) {
                        log.info("AI助理请求发送成功 - Topic: {}, Partition: {}, Offset: {}",
                                result.getRecordMetadata().topic(),
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset());
                    } else {
                        log.error("AI助理请求发送失败，已触发降级策略 - RequestId: {}", requestId, ex);
                        // 降级：缓存请求到 Redis
                        cacheFailedRequest("assistant:" + requestId, message);
                    }
                });
    }

    /**
     * 发送爽约风险打分请求（预约创建后触发，尽力而为，失败不影响预约主流程）
     * Topic: ml-noshow-score-request
     *
     * @param request 打分请求消息
     * @return 发送结果
     */
    public CompletableFuture<SendResult<String, String>> sendNoShowScoreRequest(NoShowScoreRequestMessage request) {
        log.info("发送爽约打分请求 - ReservationId: {}, PersonId: {}",
                request.getReservationId(), request.getPersonId());

        String message = convertToJson(request);
        String requestId = request.getRequestId();

        // 打分是非关键链路，失败只记警告，不重试不打扰用户
        return sendWithRetry(TOPIC_NOSHOW_SCORE_REQUEST, requestId, message, 1)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.warn("爽约打分请求发送失败（不影响预约） - ReservationId: {}",
                                request.getReservationId());
                    }
                });
    }

    /**
     * 将对象转换为 JSON 字符串
     */
    private String convertToJson(Object obj) {
        try {
            // 使用 Spring 自动配置的 ObjectMapper（已内置 JavaTimeModule，支持 LocalDate/LocalDateTime）
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            log.error("对象转换为JSON失败", e);
            throw new RuntimeException("JSON转换失败", e);
        }
    }
    
    /**
     * 带重试的发送方法
     */
    private CompletableFuture<SendResult<String, String>> sendWithRetry(
            String topic, String key, String message, int retryCount) {
        
        if (retryCount <= 0) {
            CompletableFuture<SendResult<String, String>> failedFuture = new CompletableFuture<>();
            failedFuture.completeExceptionally(new RuntimeException("Kafka 发送失败，已达最大重试次数"));
            return failedFuture;
        }
        
        return kafkaTemplate.send(topic, key, message)
                .exceptionally(ex -> {
                    log.warn("Kafka 发送失败，剩余重试次数: {}", retryCount - 1, ex);
                    try {
                        Thread.sleep(RETRY_INTERVAL_MS);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    // 递归重试
                    return sendWithRetry(topic, key, message, retryCount - 1).join();
                });
    }
    
    /**
     * 缓存失败的请求（降级策略已简化，仅记录日志）
     */
    private void cacheFailedRequest(String key, String message) {
        log.warn("Kafka 发送失败，已记录日志待后续处理: {}", key);
        // 既然已移除 Redis，此处仅做日志记录
    }
}
