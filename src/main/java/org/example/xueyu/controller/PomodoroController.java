package org.example.xueyu.controller;

import org.example.xueyu.common.result.ApiResult;
import org.example.xueyu.common.constant.MessageConstant;
import org.example.xueyu.model.dto.request.pomodoro.*;
import org.example.xueyu.model.dto.response.pomodoro.*;
import org.example.xueyu.service.PomodoroService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;

@RestController
@RequestMapping("/pomodoro")
@Tag(name = "番茄钟相关接口", description = "番茄钟管理功能")
public class PomodoroController {

    @Autowired
    private PomodoroService pomodoroService;

    /**
     * 11.1 设置番茄钟
     */
    @PostMapping("/set")
    @Operation(summary = "设置番茄钟", description = "普通用户权限，需要携带Token")
    public ApiResult<PomodoroSetResponse> setPomodoro(@Valid @RequestBody PomodoroSetRequest request) {
        PomodoroSetResponse response = pomodoroService.setPomodoro(request);
        return ApiResult.success(MessageConstant.POMODORO_SET_SUCCESS, response);
    }

    /**
     * 11.2 关闭番茄钟
     */
    @PostMapping("/close")
    @Operation(summary = "关闭番茄钟", description = "普通用户权限，需要携带Token")
    public ApiResult<String> closePomodoro(@Valid @RequestBody PomodoroCloseRequest request) {
        pomodoroService.closePomodoro(request);
        return ApiResult.success(MessageConstant.POMODORO_CLOSED);
    }
}
