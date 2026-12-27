package org.example.xueyu.service;

import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.model.dto.response.points.*;

public interface PointsService {

    /**
     * 12.1 查询赛季名字和个人积分和排名和积分排行榜
     */
    PointsMeResponse getPersonalPoints();

    /**
     * 12.2 查询赛季积分与互促伙伴积分
     */
    PointsPartnersResponse getPartnerPoints(Integer partnerId);

    /**
     * 12.3 分页查询当前用户积分流水
     */
    PageResult<PointsLedgerResponse> getPointsLedger(Integer pageNum, Integer pageSize);

    /**
     * 12.4 查询当前赛季与个人积分
     */
    SeasonCurrentResponse getCurrentSeason();

    /**
     * 统一变更积分。用户积分和流水在同一事务内更新，业务键用于防止重复入账。
     *
     * @param refreshRankings 是否同步个人及伙伴排行；赛季重置会在同一外层事务中清空排行
     * @return true 表示本次入账，false 表示该业务键已经处理
     */
    boolean changePoints(String personId, int pointsDelta, String reason, String bizKey, boolean refreshRankings);

    /**
     * 将用户积分归零并记录实际扣减流水，供赛季重置调用。
     */
    boolean resetPoints(String personId, String reason, String bizKey);

    /**
     * 按双方当前积分初始化一对伙伴的排行记录，并刷新该赛季伙伴排名。
     */
    void initializePartnerRanking(Long pairId, String personId1, String personId2);
}
