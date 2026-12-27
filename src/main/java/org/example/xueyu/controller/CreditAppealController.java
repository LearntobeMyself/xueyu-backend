package org.example.xueyu.controller;

import jakarta.validation.Valid;
import org.example.xueyu.common.constant.MessageConstant;
import org.example.xueyu.common.result.ApiResult;
import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.model.dto.request.credit.CreditAppealCreateRequest;
import org.example.xueyu.model.dto.response.credit.CreditAppealCreateResponse;
import org.example.xueyu.model.dto.response.credit.CreditAppealItemResponse;
import org.example.xueyu.service.CreditAppealService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/credit/appeal")
public class CreditAppealController {

    @Autowired
    private CreditAppealService creditAppealService;

    @PostMapping
    public ApiResult<CreditAppealCreateResponse> submit(@Valid @RequestBody CreditAppealCreateRequest request) {
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, creditAppealService.submit(request));
    }

    @GetMapping("/list")
    public ApiResult<PageResult<CreditAppealItemResponse>> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, creditAppealService.listMine(pageNum, pageSize));
    }
}
