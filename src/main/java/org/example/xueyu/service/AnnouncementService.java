package org.example.xueyu.service;

import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.model.dto.response.announcement.*;
import org.example.xueyu.model.entity.Announcement;

public interface AnnouncementService {

    /**
     * 7.1 查询系统公告列表
     */
    PageResult<Announcement> getAnnouncementList(Integer pageNum, Integer pageSize);

    /**
     * 7.2 查询系统公告详情
     */
    AnnouncementDetailResponse getAnnouncementDetail(Integer announcementId);
}
