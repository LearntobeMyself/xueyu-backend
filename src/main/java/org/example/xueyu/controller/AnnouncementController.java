package org.example.xueyu.controller;

import org.example.xueyu.common.result.ApiResult;
import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.common.constant.MessageConstant;
import org.example.xueyu.model.dto.response.announcement.*;
import org.example.xueyu.model.entity.Announcement;
import org.example.xueyu.service.AnnouncementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/announcement")
@Tag(name = "公告相关接口", description = "系统公告查询功能")
public class AnnouncementController {

    @Autowired
    private AnnouncementService announcementService;

    /**
     * 7.1 查询系统公告列表
     */
    @GetMapping("/list")
    @Operation(summary = "查询系统公告列表", description = "普通用户/管理员权限，需要携带Token")
    public ApiResult<PageResult<Announcement>> getAnnouncementList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        PageResult<Announcement> response = announcementService.getAnnouncementList(pageNum, pageSize);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 7.2 查询系统公告详情
     */
    @GetMapping("/detail/{announcementId}")
    @Operation(summary = "查询系统公告详情", description = "普通用户/管理员权限，需要携带Token")
    public ApiResult<AnnouncementDetailResponse> getAnnouncementDetail(@PathVariable Integer announcementId) {
        AnnouncementDetailResponse response = announcementService.getAnnouncementDetail(announcementId);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }
}
