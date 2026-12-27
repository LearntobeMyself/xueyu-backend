package org.example.xueyu.controller;

import org.example.xueyu.common.result.ApiResult;
import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.common.constant.MessageConstant;
import org.example.xueyu.model.dto.request.reserve.*;
import org.example.xueyu.model.dto.response.reserve.*;  
import org.example.xueyu.service.ReserveService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/reserve")
@Tag(name = "预约相关接口", description = "自习室预约管理功能")
public class ReserveController {

    @Autowired
    private ReserveService reserveService;

    /**
     * 5.1 创建预约
     */
    @PostMapping("/create")
    @Operation(summary = "创建预约", description = "普通用户权限，需要携带Token")
    public ApiResult<ReserveCreateResponse> createReservation(@Valid @RequestBody ReserveCreateRequest request) {
        ReserveCreateResponse response = reserveService.createReservation(request);
        return ApiResult.success(MessageConstant.RESERVATION_SUCCESS, response);
    }

    /**
     * 5.2 查询我的预约列表
     */
    @GetMapping("/list")
    @Operation(summary = "查询我的预约列表", description = "普通用户权限，需要携带Token")
    public ApiResult<PageResult<ReserveInfoResponse>> getMyReserveList(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        PageResult<ReserveInfoResponse> response = reserveService.getMyReserveList(status, pageNum, pageSize);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 5.3 取消预约
     */
    @PostMapping("/cancel/{reserveId}")
    @Operation(summary = "取消预约", description = "普通用户（仅限预约发起人）权限，需要携带Token")
    public ApiResult<String> cancelReservation(@PathVariable Integer reserveId) {
        reserveService.cancelReservation(reserveId);
        return ApiResult.success(MessageConstant.RESERVATION_CANCELLED);
    }

    /**
     * 5.4 签到
     */
    @PostMapping("/check-in/{reserveId}")
    @Operation(summary = "签到", description = "普通用户（仅限预约发起人）权限，需要携带Token")
    public ApiResult<ReserveCheckInResponse> checkIn(@PathVariable Integer reserveId) {
        ReserveCheckInResponse response = reserveService.checkIn(reserveId);
        return ApiResult.success(MessageConstant.CHECK_IN_SUCCESS, response);
    }

    /**
     * 5.5 签退
     */
    @PostMapping("/check-out/{reserveId}")
    @Operation(summary = "签退", description = "普通用户（仅限预约发起人）权限，需要携带Token")
    public ApiResult<ReserveCheckOutResponse> checkOut(@PathVariable Integer reserveId) {
        ReserveCheckOutResponse response = reserveService.checkOut(reserveId);
        return ApiResult.success(MessageConstant.CHECK_OUT_SUCCESS, response);
    }
}
