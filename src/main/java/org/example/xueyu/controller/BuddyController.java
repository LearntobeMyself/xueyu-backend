package org.example.xueyu.controller;

import org.example.xueyu.common.result.ApiResult;
import org.example.xueyu.common.constant.MessageConstant;
import org.example.xueyu.model.dto.request.social.BuddyAddRequest;
import org.example.xueyu.model.dto.response.social.BuddyAddResponse;
import org.example.xueyu.model.dto.response.social.BuddyResponse;
import org.example.xueyu.service.SocialService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/buddy")
@Tag(name = "社交搭子相关接口", description = "学习搭子的添加、查询与删除")
public class BuddyController {

    @Autowired
    private SocialService socialService;

    /**
     * 13.1 查询学习搭子列表
     */
    @GetMapping("/list")
    @Operation(summary = "查询学习搭子列表", description = "普通用户权限，需要携带Token")
    public ApiResult<List<BuddyResponse>> getBuddyList() {
        List<BuddyResponse> response = socialService.getBuddyList();
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 13.2 添加学习搭子
     */
    @PostMapping("/add")
    @Operation(summary = "添加学习搭子", description = "普通用户权限，需要携带Token。按学号直接添加（互促伙伴走 /partner 申请流程）")
    public ApiResult<BuddyAddResponse> addBuddy(@Valid @RequestBody BuddyAddRequest request) {
        BuddyAddResponse response = socialService.addBuddy(request);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 13.3 删除学习搭子
     */
    @DeleteMapping("/remove/{buddyId}")
    @Operation(summary = "删除学习搭子", description = "普通用户权限，需要携带Token")
    public ApiResult<String> removeBuddy(@PathVariable Long buddyId) {
        socialService.removeBuddy(buddyId);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS);
    }
}
