package org.example.xueyu.controller;

import org.example.xueyu.common.result.ApiResult;
import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.common.constant.MessageConstant;
import org.example.xueyu.model.dto.request.admin.*;
import org.example.xueyu.model.dto.response.admin.*;
import org.example.xueyu.model.entity.CreditRecord;
import org.example.xueyu.service.AdminOpsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 后台运营接口（对应前端后台管理页 admin.ts 的数据语义）
 * 所有接口仅管理员可访问（由 Spring Security 对 /admin/** 强制 RBAC）
 */
@RestController
@RequestMapping("/admin")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "后台运营相关接口", description = "仪表盘、统计、用户/自习室/座位/预约管理、审计日志（仅管理员）")
public class AdminOpsController {

    @Autowired
    private AdminOpsService adminOpsService;

    /**
     * 15.1 仪表盘统计
     */
    @GetMapping("/dashboard")
    @Operation(summary = "仪表盘统计", description = "管理员权限，需要携带Token")
    public ApiResult<AdminDashboardResponse> getDashboard() {
        AdminDashboardResponse response = adminOpsService.getDashboard();
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 15.2 经营统计（近7天/30天）
     */
    @GetMapping("/statistics")
    @Operation(summary = "经营统计", description = "管理员权限，需要携带Token。range 支持 7d（默认）/30d")
    public ApiResult<List<AdminStatisticsItem>> getStatistics(
            @RequestParam(defaultValue = "7d") String range) {
        List<AdminStatisticsItem> response = adminOpsService.getStatistics(range);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 15.3 用户列表
     */
    @GetMapping("/users")
    @Operation(summary = "用户列表", description = "管理员权限，需要携带Token。keyword 支持按姓名/学号模糊搜索")
    public ApiResult<PageResult<AdminUserResponse>> getUserList(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        PageResult<AdminUserResponse> response = adminOpsService.getUserList(pageNum, pageSize, keyword);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 15.4 用户详情
     */
    @GetMapping("/users/{userId}")
    @Operation(summary = "用户详情", description = "管理员权限，需要携带Token")
    public ApiResult<AdminUserResponse> getUserDetail(@PathVariable Long userId) {
        AdminUserResponse response = adminOpsService.getUserDetail(userId);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 15.5 用户信用分记录
     */
    @GetMapping("/users/{userId}/credit-records")
    @Operation(summary = "用户信用分记录", description = "管理员权限，需要携带Token")
    public ApiResult<PageResult<CreditRecord>> getUserCreditRecords(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        PageResult<CreditRecord> response = adminOpsService.getUserCreditRecords(userId, pageNum, pageSize);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 15.6 自习室列表
     */
    @GetMapping("/rooms")
    @Operation(summary = "自习室列表", description = "管理员权限，需要携带Token")
    public ApiResult<List<AdminRoomResponse>> getRooms() {
        List<AdminRoomResponse> response = adminOpsService.getRooms();
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 15.7 新增自习室
     */
    @PostMapping("/rooms")
    @Operation(summary = "新增自习室", description = "管理员权限，需要携带Token")
    public ApiResult<AdminRoomResponse> createRoom(@Valid @RequestBody AdminRoomCreateRequest request) {
        AdminRoomResponse response = adminOpsService.createRoom(request);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 15.8 更新自习室信息
     */
    @PatchMapping("/rooms/{roomId}")
    @Operation(summary = "更新自习室信息", description = "管理员权限，需要携带Token。仅更新传入字段")
    public ApiResult<AdminRoomResponse> updateRoom(
            @PathVariable Integer roomId,
            @Valid @RequestBody AdminRoomUpdateRequest request) {
        AdminRoomResponse response = adminOpsService.updateRoom(roomId, request);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 15.9 修改自习室状态
     */
    @PatchMapping("/rooms/{roomId}/status")
    @Operation(summary = "修改自习室状态", description = "管理员权限，需要携带Token。状态：open/closed/maintenance")
    public ApiResult<AdminRoomResponse> updateRoomStatus(
            @PathVariable Integer roomId,
            @Valid @RequestBody AdminRoomStatusRequest request) {
        AdminRoomResponse response = adminOpsService.updateRoomStatus(roomId, request);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 15.10 座位列表
     */
    @GetMapping("/seats")
    @Operation(summary = "座位列表", description = "管理员权限，需要携带Token。roomId 可选；状态含今日预约占用推导")
    public ApiResult<List<AdminSeatResponse>> getSeats(@RequestParam(required = false) Integer roomId) {
        List<AdminSeatResponse> response = adminOpsService.getSeats(roomId);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 15.11 修改座位状态
     */
    @PatchMapping("/seats/{seatId}/status")
    @Operation(summary = "修改座位状态", description = "管理员权限，需要携带Token。状态：available/paused")
    public ApiResult<AdminSeatResponse> updateSeatStatus(
            @PathVariable Integer seatId,
            @Valid @RequestBody AdminSeatStatusRequest request) {
        AdminSeatResponse response = adminOpsService.updateSeatStatus(seatId, request);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 15.12 预约列表
     */
    @GetMapping("/reservations")
    @Operation(summary = "预约列表", description = "管理员权限，需要携带Token。status 支持 pending/in_use/completed/cancelled/no_show；date 格式 yyyy-MM-dd")
    public ApiResult<PageResult<AdminReservationResponse>> getReservations(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String date,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        PageResult<AdminReservationResponse> response =
                adminOpsService.getReservations(status, date, pageNum, pageSize);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 15.13 取消预约
     */
    @PostMapping("/reservations/{reserveId}/cancel")
    @Operation(summary = "取消预约", description = "管理员权限，需要携带Token。仅未开始/进行中的预约可取消")
    public ApiResult<AdminReservationActionResponse> cancelReservation(@PathVariable Long reserveId) {
        AdminReservationActionResponse response = adminOpsService.cancelReservation(reserveId);
        return ApiResult.success(MessageConstant.RESERVATION_CANCELLED, response);
    }

    /**
     * 15.14 标记爽约
     */
    @PostMapping("/reservations/{reserveId}/no-show")
    @Operation(summary = "标记爽约", description = "管理员权限，需要携带Token。仅未开始的预约可标记，同时扣除信用分并写流水")
    public ApiResult<AdminReservationActionResponse> markNoShow(@PathVariable Long reserveId) {
        AdminReservationActionResponse response = adminOpsService.markNoShow(reserveId);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 15.15 更新公告
     */
    @PatchMapping("/announcements/{announcementId}")
    @Operation(summary = "更新公告", description = "管理员权限，需要携带Token")
    public ApiResult<String> updateAnnouncement(
            @PathVariable Long announcementId,
            @Valid @RequestBody AnnouncementUpdateRequest request) {
        adminOpsService.updateAnnouncement(announcementId, request);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS);
    }

    /**
     * 15.16 审计日志
     */
    @GetMapping("/audit-logs")
    @Operation(summary = "审计日志", description = "管理员权限，需要携带Token。分页返回后台写操作记录")
    public ApiResult<PageResult<AdminAuditLogResponse>> getAuditLogs(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        PageResult<AdminAuditLogResponse> response = adminOpsService.getAuditLogs(pageNum, pageSize);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }
}
