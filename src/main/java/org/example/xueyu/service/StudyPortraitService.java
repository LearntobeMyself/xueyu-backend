package org.example.xueyu.service;

import org.example.xueyu.model.dto.response.study.StudyPortraitResponse;

public interface StudyPortraitService {

    /**
     * 聚合当前用户近 14 天的学习画像。只读，不写学习记录、预约或番茄钟。
     */
    StudyPortraitResponse getPortrait();
}
