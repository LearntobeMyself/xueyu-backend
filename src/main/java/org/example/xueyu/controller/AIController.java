package org.example.xueyu.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.example.xueyu.common.constant.AiTaskType;
import org.example.xueyu.common.result.ApiResult;
import org.example.xueyu.common.result.ResultCode;
import org.example.xueyu.model.dto.kafka.AssistantRequestMessage;
import org.example.xueyu.model.dto.kafka.RecommendRequest;
import org.example.xueyu.model.dto.kafka.RecommendResult;
import org.example.xueyu.model.dto.request.ai.*;
import org.example.xueyu.model.dto.response.ai.*;
import org.example.xueyu.service.AgentActionService;
import org.example.xueyu.service.AiTaskService;
import org.example.xueyu.service.KafkaProducerService;
import org.example.xueyu.model.entity.MlSeatRecommendResult;
import org.example.xueyu.model.entity.MlAiAssistantResult;
import org.example.xueyu.mapper.MlSeatRecommendResultMapper;
import org.example.xueyu.mapper.MlAiAssistantResultMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

@Slf4j
@RestController
@Tag(name = "AI相关接口", description = "AI推荐和助理功能")
public class AIController {

    @Autowired
    private KafkaProducerService kafkaProducerService;

    @Autowired
    private AiTaskService aiTaskService;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @Autowired
    private MlSeatRecommendResultMapper seatRecommendResultMapper;
    
    @Autowired
    private MlAiAssistantResultMapper aiAssistantResultMapper;

    @Autowired
    private AgentActionService agentActionService;

    /**
     * 6.1 个性化座位推荐（通过 Kafka 调用 ML 服务）
     */
    @PostMapping("/recommend")
    @Operation(summary = "个性化座位推荐", description = "普通用户权限，需要携带Token。通过 Kafka 异步调用 ML 服务，调用推荐接口后，轮询此接口获取结果")
    public ApiResult<String> getSeatRecommendations(
            @RequestParam(required = false) String reserveDate,
            @RequestParam(required = false) String reserveTime,
            @RequestParam(required = false) Integer roomId,
            @RequestParam(defaultValue = "5") Integer recommendCount) {
        
        // 获取当前用户ID
        String personId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        Long userId = Long.parseLong(personId);
        
        // 构建 Kafka 消息
        RecommendRequest request = new RecommendRequest();
        request.setUserId(userId);
        request.setReserveDate(reserveDate);
        request.setReserveTime(reserveTime);
        request.setRoomId(roomId);
        request.setRecommendCount(recommendCount);
        request.setTimestamp(System.currentTimeMillis());

        String requestId = aiTaskService.create(personId, null, AiTaskType.SEAT_RECOMMEND, request);
        request.setRequestId(requestId);

        // 发送 Kafka 消息
        kafkaProducerService.sendSeatRecommendRequest(request).whenComplete((result, error) -> {
            if (error == null) {
                aiTaskService.markRunning(requestId);
            } else {
                aiTaskService.markFailed(requestId, "KAFKA_SEND_FAILED");
            }
        });

        log.info("座位推荐请求已发送 - RequestId: {}, UserId: {}", requestId, userId);

        return ApiResult.success("推荐请求已发送，请稍后查看结果", requestId);
    }

    /**
     * 6.2 AI助理（通过 Kafka 调用 ML 服务）
     */
    @PostMapping("/assistant")
    @Operation(summary = "AI助理", description = "普通用户权限，需要携带Token。通过 Kafka 异步调用 ML 服务，调用推荐接口后，轮询此接口获取结果")
    public ApiResult<String> getAssistantResponse(@Valid @RequestBody AssistantRequest request) {
        // 获取当前用户ID
        String personId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        Long userId = Long.parseLong(personId);
        
        // 构建 Kafka 消息
        AssistantRequestMessage message = new AssistantRequestMessage();
        message.setUserId(userId);
        message.setQuestion(request.getQuestion());
        message.setSessionId(request.getSessionId());
        message.setTimestamp(System.currentTimeMillis());

        String requestId = aiTaskService.create(personId, request.getSessionId(), AiTaskType.AI_ASSISTANT, message);
        message.setRequestId(requestId);

        // 发送 Kafka 消息
        kafkaProducerService.sendAssistantRequest(message).whenComplete((result, error) -> {
            if (error == null) {
                aiTaskService.markRunning(requestId);
            } else {
                aiTaskService.markFailed(requestId, "KAFKA_SEND_FAILED");
            }
        });
        
        log.info("AI助理请求已发送 - RequestId: {}, UserId: {}", requestId, userId);
        
        // 将 RequestId 放在 data 字段中返回，方便前端获取
        return ApiResult.success("问题已提交", requestId);
    }
    
    /**
     * 6.3 查询座位推荐结果（从数据库获取）
     */
    @GetMapping("/recommend/result")
    @Operation(summary = "查询座位推荐结果", description = "普通用户权限，需要携带Token。调用推荐接口后，轮询此接口获取结果")
    public ApiResult<RecommendResult> getSeatRecommendResult() {
        // 获取当前用户ID
        String personId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        
        // 从数据库查询最新的一条结果
        LambdaQueryWrapper<MlSeatRecommendResult> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MlSeatRecommendResult::getPersonId, personId)
               .orderByDesc(MlSeatRecommendResult::getCreateTime)
               .last("LIMIT 1");
        
        MlSeatRecommendResult entity = seatRecommendResultMapper.selectOne(wrapper);
        
        if (entity == null) {
            return ApiResult.error(ResultCode.BUSINESS_ERROR.getCode(), "暂无推荐结果，请先调用推荐接口");
        }
        
        try {
            // 从 JSON 字符串解析推荐列表
            List<RecommendResponse> recommendations = objectMapper.readValue(
                    entity.getRecommendations(), 
                    objectMapper.getTypeFactory().constructCollectionType(List.class, RecommendResponse.class)
            );
            
            RecommendResult result = new RecommendResult();
            result.setUserId(Long.parseLong(entity.getPersonId()));
            result.setRecommendations(recommendations);
            result.setCalculateTime(entity.getCalculateTime());
            result.setCalculateDuration(entity.getCalculateDuration());
            
            return ApiResult.success("查询成功", result);
        } catch (Exception e) {
            log.error("解析推荐结果失败", e);
            return ApiResult.error(ResultCode.INTERNAL_SERVER_ERROR.getCode(), "结果解析失败");
        }
    }
    
    /**
     * 6.4 查询 AI 助理回答结果（从数据库获取）
     */
    @GetMapping("/assistant/result/{requestId}")
    @Operation(summary = "查询AI助理回答", description = "普通用户权限，需要携带Token。调用助理接口后，使用返回的 RequestId 轮询此接口")
    public ApiResult<AssistantPollResponse> getAssistantResult(@PathVariable String requestId) {
        String personId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        // 从数据库查询
        LambdaQueryWrapper<MlAiAssistantResult> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MlAiAssistantResult::getRequestId, requestId)
                .eq(MlAiAssistantResult::getPersonId, personId);
        
        MlAiAssistantResult entity = aiAssistantResultMapper.selectOne(wrapper);
        
        if (entity == null) {
            return ApiResult.error(ResultCode.BUSINESS_ERROR.getCode(), "暂无回答结果，可能正在处理中或 RequestId 错误");
        }

        AssistantPollResponse response = new AssistantPollResponse();
        response.setAnswer(entity.getAnswer());
        response.setPendingAction(agentActionService.findPendingForRequest(requestId, personId));
        return ApiResult.success("查询成功", response);
    }
}
