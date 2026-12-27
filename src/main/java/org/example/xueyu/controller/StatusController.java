package org.example.xueyu.controller;

import org.example.xueyu.common.result.ApiResult;
import org.example.xueyu.common.constant.MessageConstant;
import org.example.xueyu.model.dto.request.social.StatusCreateRequest;
import org.example.xueyu.model.dto.response.social.LikeResponse;
import org.example.xueyu.model.dto.response.social.StatusCreateResponse;
import org.example.xueyu.model.dto.response.social.StatusResponse;
import org.example.xueyu.service.SocialService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/status")
@Tag(name = "学习状态相关接口", description = "学习状态的发布、查询与点赞")
public class StatusController {

    @Autowired
    private SocialService socialService;

    /**
     * 13.9 查询学习状态列表
     */
    @GetMapping("/list")
    @Operation(summary = "查询学习状态列表", description = "普通用户权限，需要携带Token。返回最新50条")
    public ApiResult<List<StatusResponse>> getStatusList() {
        List<StatusResponse> response = socialService.getStatusList();
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 13.10 发布学习状态
     */
    @PostMapping("/create")
    @Operation(summary = "发布学习状态", description = "普通用户权限，需要携带Token")
    public ApiResult<StatusCreateResponse> createStatus(@Valid @RequestBody StatusCreateRequest request) {
        StatusCreateResponse response = socialService.createStatus(request);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 13.11 点赞学习状态
     */
    @PostMapping("/like/{statusId}")
    @Operation(summary = "点赞学习状态", description = "普通用户权限，需要携带Token。一人一赞，重复点赞报错")
    public ApiResult<LikeResponse> likeStatus(@PathVariable Long statusId) {
        LikeResponse response = socialService.likeStatus(statusId);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }
}
