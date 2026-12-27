package org.example.xueyu.service;

import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.model.dto.response.ranking.RankingItemResponse;

public interface RankingService {

    /**
     * 查询当前赛季积分排行榜（分页）
     */
    PageResult<RankingItemResponse> getRankingList(Integer pageNum, Integer pageSize);
}
