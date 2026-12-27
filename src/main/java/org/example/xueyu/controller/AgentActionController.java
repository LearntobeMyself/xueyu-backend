package org.example.xueyu.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.xueyu.common.constant.MessageConstant;
import org.example.xueyu.common.result.ApiResult;
import org.example.xueyu.model.dto.response.ai.AgentActionResponse;
import org.example.xueyu.service.AgentActionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/agent/action")
@Tag(name = "Agent写操作接口", description = "查询、确认或取消待执行的助理写操作")
public class AgentActionController {

    @Autowired
    private AgentActionService agentActionService;

    @GetMapping("/{actionId}")
    @Operation(summary = "查询写操作草稿", description = "仅返回当前登录用户自己的草稿")
    public ApiResult<AgentActionResponse> getAction(@PathVariable String actionId) {
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, agentActionService.getCurrentUserAction(actionId));
    }

    @PostMapping("/{actionId}/confirm")
    @Operation(summary = "确认写操作草稿", description = "用户确认后由后端执行对应业务并写审计")
    public ApiResult<AgentActionResponse> confirm(@PathVariable String actionId) {
        return ApiResult.success("操作已确认", agentActionService.confirm(actionId));
    }

    @PostMapping("/{actionId}/cancel")
    @Operation(summary = "取消写操作草稿", description = "用户取消后草稿作废，不会产生写副作用")
    public ApiResult<AgentActionResponse> cancel(@PathVariable String actionId) {
        return ApiResult.success("操作已取消", agentActionService.cancel(actionId));
    }
}
