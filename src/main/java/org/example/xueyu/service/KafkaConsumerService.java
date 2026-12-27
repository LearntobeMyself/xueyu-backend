package org.example.xueyu.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.example.xueyu.model.dto.kafka.*;
import org.example.xueyu.service.KafkaConsumerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Service;

/**
 * Kafka 消息消费者服务
 * 负责接收 Python ML 服务的处理结果，并直接保存到 MySQL 数据库
 */
@Slf4j
@Service
public class KafkaConsumerService {

    public KafkaConsumerService() {
        log.info("========== KafkaConsumerService 已加载 ==========");
    }

    /**
     * 消费爽约风险打分结果
     * Topic: ml-noshow-score-result
     * 高风险预约：创建站内通知 + WebSocket 实时推送；中低风险只落库不提醒
     */
    @KafkaListener(topics = "ml-noshow-score-result", groupId = "${spring.kafka.consumer.group-id}")
    public void consumeNoShowScoreResult(ConsumerRecord<String, String> record, Acknowledgment ack) {
        try {
            JsonNode node = objectMapper.readTree(record.value());
            String personId = node.path("personId").asText("");
            String riskLevel = node.path("riskLevel").asText("");
            double riskScore = node.path("riskScore").asDouble(0);
            long reservationId = node.path("reservationId").asLong();
            String reserveDate = node.path("reserveDate").asText("");
            String startTime = node.path("startTime").asText("");

            if (personId.isEmpty() || !"高".equals(riskLevel)) {
                log.info("爽约打分结果（无需提醒） - PersonId: {}, ReservationId: {}, Level: {}, Score: {}",
                        personId, reservationId, riskLevel, riskScore);
                ack.acknowledge();
                return;
            }

            String title = "爽约风险提醒";
            String content = String.format(
                    "您 %s %s 的预约爽约风险较高（模型评估 %.0f%%）。请合理安排时间按时签到；"
                            + "如计划有变，请提前取消预约，以免影响信用分。",
                    reserveDate, startTime, riskScore * 100);

            notificationService.create(personId, "RESERVE_RISK", title, content, reservationId,
                    "RESERVE_RISK:" + reservationId + ":" + personId);
            ack.acknowledge();
            log.info("已发送爽约风险提醒 - PersonId: {}, ReservationId: {}, Score: {}",
                    personId, reservationId, riskScore);
        } catch (Exception e) {
            log.error("爽约打分结果处理失败", e);
            throw e instanceof RuntimeException runtime ? runtime : new IllegalStateException(e);
        }
    }

    @Autowired
    private ObjectMapper objectMapper;
    
    @Autowired
    private AiResultService aiResultService;

    @Autowired
    private NotificationService notificationService;

    /**
     * 消费座位推荐结果
     * Topic: seat-recommend-result
     *
     * @param record Kafka 消息记录
     * @param ack 手动确认
     */
    @KafkaListener(topics = "seat-recommend-result", groupId = "${spring.kafka.consumer.group-id}")
    public void consumeSeatRecommendResult(ConsumerRecord<String, String> record, Acknowledgment ack) {
        String message = record.value();
        log.info("收到座位推荐结果 - Offset: {}", record.offset());
        
        try {
            RecommendResult result = objectMapper.readValue(message, RecommendResult.class);
            aiResultService.acceptSeatResult(record.key(), result);
            log.info("座位推荐结果已存入数据库 - UserId: {}, 耗时: {}ms", result.getUserId(), result.getCalculateDuration());
            ack.acknowledge();
        } catch (AiResultContractException | JsonProcessingException e) {
            log.error("座位推荐结果契约无效，已忽略该消息", e);
            ack.acknowledge();
        } catch (Exception e) {
            log.error("座位推荐结果持久化失败，等待Kafka重投", e);
            throw asRuntime(e);
        }
    }

    @KafkaListener(topics = "todo-suggestion-result", groupId = "${spring.kafka.consumer.group-id}")
    public void consumeTodoSuggestionResult(ConsumerRecord<String, String> record, Acknowledgment ack) {
        String message = record.value();
        log.info("收到待办建议结果 - Offset: {}", record.offset());
        
        try {
            TodoSuggestionResult result = objectMapper.readValue(message, TodoSuggestionResult.class);
            aiResultService.acceptTodoResult(record.key(), result);
            log.info("待办建议结果已存入数据库 - UserId: {}", result.getUserId());
            ack.acknowledge();
        } catch (AiResultContractException | JsonProcessingException e) {
            log.error("待办建议结果契约无效，已忽略该消息", e);
            ack.acknowledge();
        } catch (Exception e) {
            log.error("待办建议结果持久化失败，等待Kafka重投", e);
            throw asRuntime(e);
        }
    }

    @KafkaListener(topics = "ai-assistant-result", groupId = "${spring.kafka.consumer.group-id}")
    public void consumeAssistantResult(ConsumerRecord<String, String> record, Acknowledgment ack) {
        String message = record.value();
        log.info("========== 收到AI助理结果 ==========");
        log.info("Topic: {}", record.topic());
        log.info("Partition: {}", record.partition());
        log.info("Offset: {}", record.offset());
        log.info("Message: {}", message);
        
        try {
            AssistantResultMessage result = objectMapper.readValue(message, AssistantResultMessage.class);
            log.info("解析成功 - RequestId: {}, UserId: {}", result.getRequestId(), result.getUserId());
            aiResultService.acceptAssistantResult(record.key(), result);
            log.info("AI助理结果已成功存入数据库 - RequestId: {}", result.getRequestId());
            ack.acknowledge();
        } catch (AiResultContractException | JsonProcessingException e) {
            log.error("AI助理结果契约无效，已忽略该消息 - Message: {}", message, e);
            ack.acknowledge();
        } catch (Exception e) {
            log.error("AI助理结果持久化失败，等待Kafka重投 - Message: {}", message, e);
            throw asRuntime(e);
        }
    }

    private RuntimeException asRuntime(Exception exception) {
        return exception instanceof RuntimeException runtime
                ? runtime : new IllegalStateException(exception);
    }
}
