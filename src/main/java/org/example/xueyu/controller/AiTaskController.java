package org.example.xueyu.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.xueyu.common.constant.MessageConstant;
import org.example.xueyu.common.result.ApiResult;
import org.example.xueyu.model.dto.response.ai.AiTaskResponse;
import org.example.xueyu.service.AiTaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "AI任务接口", description = "查询当前用户的异步AI任务")
public class AiTaskController {

    @Autowired
    private AiTaskService aiTaskService;

    @GetMapping("/ai/tasks/{requestId}")
    @Operation(summary = "查询AI任务", description = "仅返回当前登录用户自己的任务")
    public ApiResult<AiTaskResponse> getTask(@PathVariable String requestId) {
        return ApiResult.success(
                MessageConstant.OPERATION_SUCCESS,
                aiTaskService.getCurrentUserTask(requestId));
    }
}
