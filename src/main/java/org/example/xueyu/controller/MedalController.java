package org.example.xueyu.controller;

import org.example.xueyu.common.result.ApiResult;
import org.example.xueyu.common.constant.MessageConstant;
import org.example.xueyu.model.dto.response.medal.*;
import org.example.xueyu.service.MedalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/medal")
@Tag(name = "勋章相关接口", description = "个人勋章查询功能")
public class MedalController {

    @Autowired
    private MedalService medalService;

    /**
     * 13.1 查询个人勋章列表
     */
    @GetMapping("/list")
    @Operation(summary = "查询个人勋章列表", description = "普通用户权限，需要携带Token")
    public ApiResult<MedalListResponse> getMedalList() {
        MedalListResponse response = medalService.getMedalList();
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 13.2 查询勋章详情
     */
    @GetMapping("/detail/{medalId}")
    @Operation(summary = "查询勋章详情", description = "普通用户权限，需要携带Token")
    public ApiResult<MedalDetailResponse> getMedalDetail(@PathVariable Integer medalId) {
        MedalDetailResponse response = medalService.getMedalDetail(medalId);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }
}
