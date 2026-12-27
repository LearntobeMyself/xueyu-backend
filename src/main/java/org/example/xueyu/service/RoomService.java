package org.example.xueyu.service;

import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.model.dto.response.room.*;
import org.example.xueyu.model.entity.StudyRoom;

public interface RoomService {

    /**
     * 4.1 获取自习室列表
     */
    PageResult<StudyRoom> getRoomList(String campus, Integer pageNum, Integer pageSize);

    /**
     * 4.2 获取座位列表
     */
    PageResult<SeatInfoResponse> getSeatList(Integer roomId, String seatType, Integer status, Boolean hasPower, Boolean hasWindow, Integer pageNum, Integer pageSize);

    /**
     * 4.3 座位详情
     */
    SeatDetailResponse getSeatDetail(Integer seatId);
}
