package org.example.xueyu.service;

import org.example.xueyu.model.dto.response.medal.*;

public interface MedalService {

    /**
     * 13.1 查询个人勋章列表
     */
    MedalListResponse getMedalList();

    /**
     * 13.2 查询勋章详情
     */
    MedalDetailResponse getMedalDetail(Integer medalId);
}
