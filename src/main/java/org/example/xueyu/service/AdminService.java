package org.example.xueyu.service;

import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.model.dto.request.admin.*;
import org.example.xueyu.model.dto.response.admin.*;

public interface AdminService {

    /**
     * 14.1 修改用户信用分
     */
    CreditUpdateResponse updateCredit(CreditUpdateRequest request);

    /**
     * 14.2 查询全量预约列表
     */
    PageResult<AdminReserveInfoResponse> getReserveList(String status, String reserveDate, Integer pageNum, Integer pageSize);

    /**
     * 14.3 新增系统公告
     */
    AnnouncementCreateResponse createAnnouncement(AnnouncementCreateRequest request);

    /**
     * 14.4 修改赛季主题并清空用户积分
     */
    SeasonUpdateResponse updateSeason(SeasonUpdateRequest request);

    /**
     * 14.5 给用户发布勋章
     */
    AdminMedalResponse sendMedal(AdminMedalRequest request);
}
