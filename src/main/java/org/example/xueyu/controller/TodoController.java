package org.example.xueyu.controller;

import lombok.extern.slf4j.Slf4j;
import org.example.xueyu.common.constant.AiTaskType;
import org.example.xueyu.common.result.ApiResult;
import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.common.constant.MessageConstant;
import org.example.xueyu.common.result.ResultCode;
import org.example.xueyu.model.dto.kafka.TodoSuggestionRequest;
import org.example.xueyu.model.dto.request.todo.*;
import org.example.xueyu.model.dto.response.todo.*;
import org.example.xueyu.model.entity.Todo;
import org.example.xueyu.service.KafkaProducerService;
import org.example.xueyu.service.AiTaskService;
import org.example.xueyu.service.TodoService;
import org.example.xueyu.model.entity.MlTodoSuggestionResult;
import org.example.xueyu.mapper.MlTodoSuggestionResultMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

@Slf4j
@RestController
@RequestMapping("/todo")
@Tag(name = "待办任务相关接口", description = "待办任务管理功能")
public class TodoController {

    @Autowired
    private TodoService todoService;
    
    @Autowired
    private KafkaProducerService kafkaProducerService;

    @Autowired
    private AiTaskService aiTaskService;
    
    @Autowired
    private MlTodoSuggestionResultMapper todoSuggestionResultMapper;

    /**
     * 8.1 新增待办任务
     */
    @PostMapping("/create")
    @Operation(summary = "新增待办任务", description = "普通用户权限，需要携带Token")
    public ApiResult<TodoCreateResponse> createTodo(@Valid @RequestBody TodoCreateRequest request) {
        TodoCreateResponse response = todoService.createTodo(request);
        return ApiResult.success(MessageConstant.TODO_CREATE_SUCCESS, response);
    }

    /**
     * 8.2 查询待办任务列表
     */
    @GetMapping("/list")
    @Operation(summary = "查询待办任务列表", description = "普通用户权限，需要携带Token")
    public ApiResult<PageResult<Todo>> getTodoList(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        PageResult<Todo> response = todoService.getTodoList(status, pageNum, pageSize);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 8.3 修改待办任务状态
     */
    @PutMapping("/{todoId}/status")
    @Operation(summary = "修改待办任务状态", description = "普通用户权限，需要携带Token")
    public ApiResult<TodoStatusResponse> updateTodoStatus(
            @PathVariable Integer todoId,
            @Valid @RequestBody TodoStatusRequest request) {
        TodoStatusResponse response = todoService.updateTodoStatus(todoId, request);
        return ApiResult.success(MessageConstant.TODO_STATUS_UPDATE_SUCCESS, response);
    }

    /**
     * 8.4 删除待办任务
     */
    @DeleteMapping("/delete/{todoId}")
    @Operation(summary = "删除待办任务", description = "普通用户权限，需要携带Token")
    public ApiResult<String> deleteTodo(@PathVariable Integer todoId) {
        todoService.deleteTodo(todoId);
        return ApiResult.success(MessageConstant.TODO_DELETE_SUCCESS);
    }
    
    /**
     * 8.5 获取待办学习建议（通过 Kafka 调用 ML 服务）
     */
    @PostMapping("/suggestion")
    @Operation(summary = "获取待办学习建议", description = "普通用户权限，需要携带Token。通过 Kafka 异步调用 ML 服务，调用推荐接口后，轮询此接口获取结果")
    public ApiResult<String> getTodoSuggestion() {
        // 获取当前用户ID
        String personId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        Long userId = Long.parseLong(personId);
        
        // 从数据库查询该用户的进行中待办事项
        java.util.List<Todo> inProgressTodos = todoService.getInProgressTodos(personId);
        
        if (inProgressTodos == null || inProgressTodos.isEmpty()) {
            return ApiResult.error(400, "暂无进行中的待办事项，请先添加待办");
        }
        
        // 构建 Kafka 消息
        TodoSuggestionRequest request = new TodoSuggestionRequest();
        request.setUserId(userId);
        request.setInProgressTodos(inProgressTodos);
        request.setTimestamp(System.currentTimeMillis());

        String requestId = aiTaskService.create(personId, null, AiTaskType.TODO_SUGGESTION, request);
        request.setRequestId(requestId);

        // 发送 Kafka 消息
        kafkaProducerService.sendTodoSuggestionRequest(request).whenComplete((result, error) -> {
            if (error == null) {
                aiTaskService.markRunning(requestId);
            } else {
                aiTaskService.markFailed(requestId, "KAFKA_SEND_FAILED");
            }
        });

        log.info("待办建议请求已发送 - RequestId: {}, UserId: {}, TodoCount: {}",
                requestId, userId, inProgressTodos.size());

        return ApiResult.success("建议请求已发送，请稍后查看结果", requestId);
    }
    
    /**
     * 8.6 查询待办建议结果（从数据库获取）
     */
    @GetMapping("/suggestion/result")
    @Operation(summary = "查询待办建议结果", description = "普通用户权限，需要携带Token。调用建议接口后，轮询此接口获取结果")
    public ApiResult<String> getTodoSuggestionResult() {
        // 获取当前用户ID
        String personId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        
        // 从数据库查询最新的一条结果
        LambdaQueryWrapper<MlTodoSuggestionResult> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MlTodoSuggestionResult::getPersonId, personId)
               .orderByDesc(MlTodoSuggestionResult::getCreateTime)
               .last("LIMIT 1");
        
        MlTodoSuggestionResult entity = todoSuggestionResultMapper.selectOne(wrapper);
        
        if (entity == null) {
            return ApiResult.error(ResultCode.BUSINESS_ERROR.getCode(), "暂无建议结果，请先调用建议接口");
        }
        
        return ApiResult.success("查询成功", entity.getSuggestion());
    }
}
