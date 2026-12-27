package org.example.xueyu.controller;

import org.example.xueyu.common.result.ApiResult;
import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.common.constant.MessageConstant;
import org.example.xueyu.model.dto.request.partner.*;
import org.example.xueyu.model.dto.response.partner.*;
import org.example.xueyu.service.PartnerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/partner")
@Tag(name = "伙伴相关接口", description = "学习伙伴管理功能")
public class PartnerController {

    @Autowired
    private PartnerService partnerService;

    /**
     * 10.1 发送伙伴请求
     */
    @PostMapping("/request/send")
    @Operation(summary = "发送伙伴请求", description = "普通用户权限，需要携带Token")
    public ApiResult<PartnerResponse> sendPartnerRequest(@Valid @RequestBody PartnerRequest request) {
        PartnerResponse response = partnerService.sendPartnerRequest(request);
        return ApiResult.success(MessageConstant.REQUEST_SENT, response);
    }

    /**
     * 10.2 查看伙伴请求列表
     */
    @GetMapping("/request/list")
    @Operation(summary = "查看伙伴请求列表", description = "普通用户权限，需要携带Token")
    public ApiResult<PageResult<org.example.xueyu.model.entity.PartnerRequest>> getPartnerRequestList(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        PageResult<org.example.xueyu.model.entity.PartnerRequest> response = partnerService.getPartnerRequestList(status, pageNum, pageSize);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 10.3 处理互促学习伙伴请求
     */
    @PutMapping("/request/status/{requestId}")
    @Operation(summary = "处理互促学习伙伴请求", description = "普通用户（接收方）权限，需要携带Token")
    public ApiResult<PartnerStatusResponse> handlePartnerRequest(
            @PathVariable Integer requestId,
            @Valid @RequestBody PartnerStatusRequest request) {
        PartnerStatusResponse response = partnerService.handlePartnerRequest(requestId, request);
        String message = "ACCEPT".equals(request.getAction())
                ? MessageConstant.REQUEST_ACCEPTED
                : MessageConstant.REQUEST_REJECTED;
        return ApiResult.success(message, response);
    }

    /**
     * 10.4 查看互促学习伙伴关系列表
     */
    @GetMapping("/list")
    @Operation(summary = "查看互促学习伙伴关系列表", description = "普通用户权限，需要携带Token")
    public ApiResult<PageResult<PartnerItemResponse>> getPartnerList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        PageResult<PartnerItemResponse> response = partnerService.getPartnerList(pageNum, pageSize);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 10.5 删除互促学习伙伴关系
     */
    @DeleteMapping("/delete/{partnerId}")
    @Operation(summary = "删除互促学习伙伴关系", description = "普通用户权限，需要携带Token")
    public ApiResult<String> deletePartner(@PathVariable Integer partnerId) {
        partnerService.deletePartner(partnerId);
        return ApiResult.success(MessageConstant.PARTNER_DELETED);
    }

    /**
     * 10.6 发送学习提醒
     */
    @PostMapping("/reminder/send/{partnerId}")
    @Operation(summary = "发送学习提醒", description = "普通用户权限，需要携带Token")
    public ApiResult<PartnerReminderResponse> sendReminder(
            @PathVariable Integer partnerId,
            @Valid @RequestBody PartnerReminderRequest request) {
        PartnerReminderResponse response = partnerService.sendReminder(partnerId, request);
        return ApiResult.success(MessageConstant.REMINDER_SENT, response);
    }

    /**
     * 10.7 查询被提醒消息列表
     */
    @GetMapping("/reminder/list")
    @Operation(summary = "查询被提醒消息列表", description = "普通用户权限，需要携带Token")
    public ApiResult<PartnerReminderListResponse> getReminderList() {
        PartnerReminderListResponse response = partnerService.getReminderList();
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }
}
