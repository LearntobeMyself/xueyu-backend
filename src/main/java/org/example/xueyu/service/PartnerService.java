package org.example.xueyu.service;

import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.model.dto.request.partner.*;
import org.example.xueyu.model.dto.response.partner.*;

public interface PartnerService {

    /**
     * 10.1 发送伙伴请求
     */
    PartnerResponse sendPartnerRequest(PartnerRequest request);

    /**
     * 10.2 查看伙伴请求列表
     */
    PageResult<org.example.xueyu.model.entity.PartnerRequest> getPartnerRequestList(String status, Integer pageNum, Integer pageSize);

    /**
     * 10.3 处理互促学习伙伴请求
     */
    PartnerStatusResponse handlePartnerRequest(Integer requestId, PartnerStatusRequest request);

    /**
     * 10.4 查看互促学习伙伴关系列表
     */
    PageResult<PartnerItemResponse> getPartnerList(Integer pageNum, Integer pageSize);

    /**
     * 10.5 删除互促学习伙伴关系
     */
    void deletePartner(Integer partnerId);

    /**
     * 10.6 发送学习提醒
     */
    PartnerReminderResponse sendReminder(Integer partnerId, PartnerReminderRequest request);

    /**
     * 10.7 查询被提醒消息列表
     */
    PartnerReminderListResponse getReminderList();
}
