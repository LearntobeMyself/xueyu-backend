package org.example.xueyu.controller;

import org.example.xueyu.common.result.ApiResult;
import org.example.xueyu.common.constant.MessageConstant;
import org.example.xueyu.model.dto.request.social.ShareCommentRequest;
import org.example.xueyu.model.dto.request.social.ShareCreateRequest;
import org.example.xueyu.model.dto.response.social.*;
import org.example.xueyu.service.SocialService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/share")
@Tag(name = "知识分享相关接口", description = "知识分享的发布、查询、点赞与评论")
public class ShareController {

    @Autowired
    private SocialService socialService;

    /**
     * 13.4 分页查询知识分享列表
     */
    @GetMapping("/list")
    @Operation(summary = "查询知识分享列表", description = "普通用户权限，需要携带Token")
    public ApiResult<org.example.xueyu.common.result.PageResult<ShareResponse>> getShareList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        org.example.xueyu.common.result.PageResult<ShareResponse> response =
                socialService.getShareList(pageNum, pageSize);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 13.5 发布知识分享
     */
    @PostMapping("/create")
    @Operation(summary = "发布知识分享", description = "普通用户权限，需要携带Token")
    public ApiResult<ShareCreateResponse> createShare(@Valid @RequestBody ShareCreateRequest request) {
        ShareCreateResponse response = socialService.createShare(request);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 13.6 点赞知识分享
     */
    @PostMapping("/like/{shareId}")
    @Operation(summary = "点赞知识分享", description = "普通用户权限，需要携带Token。一人一赞，重复点赞报错")
    public ApiResult<LikeResponse> likeShare(@PathVariable Long shareId) {
        LikeResponse response = socialService.likeShare(shareId);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 13.7 查询分享评论列表
     */
    @GetMapping("/{shareId}/comments")
    @Operation(summary = "查询分享评论列表", description = "普通用户权限，需要携带Token")
    public ApiResult<List<ShareCommentResponse>> getShareComments(@PathVariable Long shareId) {
        List<ShareCommentResponse> response = socialService.getShareComments(shareId);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 13.8 发表分享评论
     */
    @PostMapping("/{shareId}/comments")
    @Operation(summary = "发表分享评论", description = "普通用户权限，需要携带Token")
    public ApiResult<ShareCommentResponse> addShareComment(
            @PathVariable Long shareId,
            @Valid @RequestBody ShareCommentRequest request) {
        ShareCommentResponse response = socialService.addShareComment(shareId, request);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }
}
