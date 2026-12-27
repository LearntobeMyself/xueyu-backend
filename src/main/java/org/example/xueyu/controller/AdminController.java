package org.example.xueyu.controller;

import org.example.xueyu.common.result.ApiResult;
import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.common.constant.MessageConstant;
import org.example.xueyu.model.dto.request.admin.*;
import org.example.xueyu.model.dto.response.admin.*;
import org.example.xueyu.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin")
@Tag(name = "管理员相关接口", description = "管理员操作相关接口")
public class AdminController {

    @Autowired
    private AdminService adminService;

    /**
     * 14.1 修改用户信用分
     */
    @PostMapping("/credit/update")
    @Operation(summary = "修改用户信用分", description = "管理员权限，需要携带Token")
    public ApiResult<CreditUpdateResponse> updateCredit(@Valid @RequestBody CreditUpdateRequest request) {
        CreditUpdateResponse response = adminService.updateCredit(request);
        return ApiResult.success(MessageConstant.CREDIT_UPDATE_SUCCESS, response);
    }

    /**
     * 14.2 查询全量预约列表
     */
    @GetMapping("/reserve/list")
    @Operation(summary = "查询全量预约列表", description = "管理员权限，需要携带Token")
    public ApiResult<PageResult<AdminReserveInfoResponse>> getReserveList(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String reserveDate,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        PageResult<AdminReserveInfoResponse> response = adminService.getReserveList(status, reserveDate, pageNum, pageSize);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 14.3 新增系统公告
     */
    @PostMapping("/announcement/create")
    @Operation(summary = "新增系统公告", description = "管理员权限，需要携带Token")
    public ApiResult<AnnouncementCreateResponse> createAnnouncement(@Valid @RequestBody AnnouncementCreateRequest request) {
        AnnouncementCreateResponse response = adminService.createAnnouncement(request);
        return ApiResult.success(MessageConstant.ANNOUNCEMENT_PUBLISH_SUCCESS, response);
    }

    /**
     * 14.4 修改赛季主题并清空用户积分
     */
    @PostMapping("/season/update")
    @Operation(summary = "修改赛季主题并清空用户积分", description = "超级管理员权限，需要携带Token")
    public ApiResult<SeasonUpdateResponse> updateSeason(@Valid @RequestBody SeasonUpdateRequest request) {
        SeasonUpdateResponse response = adminService.updateSeason(request);
        return ApiResult.success(MessageConstant.SEASON_UPDATE_SUCCESS, response);
    }

    /**
     * 14.5 给用户发布勋章
     */
    @PostMapping("/medal/send")
    @Operation(summary = "给用户发布勋章", description = "管理员权限，需要携带Token")
    public ApiResult<AdminMedalResponse> sendMedal(@Valid @RequestBody AdminMedalRequest request) {
        AdminMedalResponse response = adminService.sendMedal(request);
        return ApiResult.success(MessageConstant.MEDAL_PUBLISH_SUCCESS, response);
    }
}
