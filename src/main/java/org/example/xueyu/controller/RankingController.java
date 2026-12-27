package org.example.xueyu.controller;

import org.example.xueyu.common.result.ApiResult;
import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.common.constant.MessageConstant;
import org.example.xueyu.model.dto.response.ranking.RankingItemResponse;
import org.example.xueyu.service.RankingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/ranking")
@Tag(name = "排行榜相关接口", description = "赛季积分排行榜查询")
public class RankingController {

    @Autowired
    private RankingService rankingService;

    /**
     * 12.3 查询积分排行榜
     */
    @GetMapping("/list")
    @Operation(summary = "查询积分排行榜", description = "普通用户权限，需要携带Token。按当前用户所在赛季返回分页排行榜")
    public ApiResult<PageResult<RankingItemResponse>> getRankingList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        PageResult<RankingItemResponse> response = rankingService.getRankingList(pageNum, pageSize);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }
}
