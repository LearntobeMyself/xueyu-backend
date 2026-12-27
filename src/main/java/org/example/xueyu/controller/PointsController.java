package org.example.xueyu.controller;

import org.example.xueyu.common.result.ApiResult;
import org.example.xueyu.common.constant.MessageConstant;
import org.example.xueyu.model.dto.response.points.*;
import org.example.xueyu.service.PointsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/points")
@Tag(name = "积分相关接口", description = "积分查询和排行榜功能")
public class PointsController {

    @Autowired
    private PointsService pointsService;

    /**
     * 12.1 查询赛季名字和个人积分和排名和积分排行榜
     */
    @GetMapping("/me")
    @Operation(summary = "查询个人积分和排行榜", description = "普通用户权限，需要携带Token")
    public ApiResult<PointsMeResponse> getPersonalPoints() {
        PointsMeResponse response = pointsService.getPersonalPoints();
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 12.2 查询赛季积分与互促伙伴积分
     */
    @GetMapping("/partners/{partnerId}")
    @Operation(summary = "查询赛季积分与互促伙伴积分", description = "普通用户权限，需要携带Token")
    public ApiResult<PointsPartnersResponse> getPartnerPoints(@PathVariable Integer partnerId) {
        PointsPartnersResponse response = pointsService.getPartnerPoints(partnerId);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }
}
