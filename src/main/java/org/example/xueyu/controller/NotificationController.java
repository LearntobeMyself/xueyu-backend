package org.example.xueyu.controller;

import org.example.xueyu.common.result.ApiResult;
import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.common.constant.MessageConstant;
import org.example.xueyu.model.dto.response.notification.NotificationResponse;
import org.example.xueyu.model.dto.response.notification.NotificationUnreadCountResponse;
import org.example.xueyu.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Tag(name = "通知提醒相关接口", description = "站内通知与未读提醒的查询、已读标记")
public class NotificationController {

    @Autowired
    private NotificationService notificationService;

    /**
     * 16.1 分页查询通知列表
     */
    @GetMapping("/notifications")
    @Operation(summary = "分页查询通知列表", description = "普通用户权限，需要携带Token。可按已读状态过滤")
    public ApiResult<PageResult<NotificationResponse>> getNotifications(
            @RequestParam(required = false) Boolean isRead,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        PageResult<NotificationResponse> response = notificationService.list(pageNum, pageSize, isRead);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 16.5 查询未读通知总数
     */
    @GetMapping("/notifications/unread-count")
    @Operation(summary = "查询未读通知总数", description = "普通用户权限，需要携带Token。按数据库统计，不受提醒列表50条上限限制")
    public ApiResult<NotificationUnreadCountResponse> getUnreadCount() {
        NotificationUnreadCountResponse response = new NotificationUnreadCountResponse();
        response.setUnreadCount(notificationService.unreadCount());
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 16.2 查询未读提醒列表
     */
    @GetMapping("/reminders")
    @Operation(summary = "查询未读提醒列表", description = "普通用户权限，需要携带Token。返回最新50条未读通知")
    public ApiResult<List<NotificationResponse>> getReminders() {
        List<NotificationResponse> response = notificationService.unreadList();
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 16.3 标记提醒为已读
     */
    @PatchMapping("/reminders/{id}/read")
    @Operation(summary = "标记提醒为已读", description = "普通用户权限，需要携带Token。仅能标记本人的通知，幂等")
    public ApiResult<String> markReminderRead(@PathVariable("id") Long notificationId) {
        notificationService.markRead(notificationId);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS);
    }

    /**
     * 16.4 标记通知为已读
     */
    @PatchMapping("/notifications/{id}/read")
    @Operation(summary = "标记通知为已读", description = "普通用户权限，需要携带Token。仅能标记本人的通知，幂等")
    public ApiResult<String> markNotificationRead(@PathVariable("id") Long notificationId) {
        notificationService.markRead(notificationId);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS);
    }
}
