package org.example.xueyu.controller;

import jakarta.validation.Valid;
import org.example.xueyu.common.constant.MessageConstant;
import org.example.xueyu.common.result.ApiResult;
import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.model.dto.request.admin.CreditAppealReviewRequest;
import org.example.xueyu.model.dto.response.admin.AdminCreditAppealResponse;
import org.example.xueyu.model.dto.response.admin.CreditAppealReviewResponse;
import org.example.xueyu.service.CreditAppealService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/credit/appeal")
public class AdminCreditAppealController {

    @Autowired
    private CreditAppealService creditAppealService;

    @GetMapping("/list")
    public ApiResult<PageResult<AdminCreditAppealResponse>> list(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS,
                creditAppealService.listForAdmin(status, pageNum, pageSize));
    }

    @PostMapping("/{appealId}/review")
    public ApiResult<CreditAppealReviewResponse> review(
            @PathVariable Long appealId,
            @Valid @RequestBody CreditAppealReviewRequest request) {
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, creditAppealService.review(appealId, request));
    }
}
