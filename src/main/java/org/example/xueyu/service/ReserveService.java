package org.example.xueyu.service;

import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.model.dto.request.reserve.*;
import org.example.xueyu.model.dto.response.reserve.*;  

public interface ReserveService {

    /**
     * 5.1 创建预约
     */
    ReserveCreateResponse createReservation(ReserveCreateRequest request);

    /**
     * 5.2 查询我的预约列表
     */
    PageResult<ReserveInfoResponse> getMyReserveList(String status, Integer pageNum, Integer pageSize);

    /**
     * 5.3 取消预约
     */
    void cancelReservation(Integer reserveId);

    /**
     * 5.4 签到
     */
    ReserveCheckInResponse checkIn(Integer reserveId);

    /**
     * 5.5 签退
     */
    ReserveCheckOutResponse checkOut(Integer reserveId);
}
