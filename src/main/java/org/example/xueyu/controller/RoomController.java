package org.example.xueyu.controller;

import org.example.xueyu.common.result.ApiResult;
import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.common.constant.MessageConstant;
import org.example.xueyu.model.dto.response.room.*;
import org.example.xueyu.model.entity.StudyRoom;
import org.example.xueyu.service.RoomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "自习室相关接口", description = "自习室和座位查询功能")
public class RoomController {

    @Autowired
    private RoomService roomService;

    /**
     * 4.1 获取自习室列表
     */
    @GetMapping("/room/list")
    @Operation(summary = "获取自习室列表", description = "匿名访问，无权限限制")
    public ApiResult<PageResult<StudyRoom>> getRoomList(
            @RequestParam String campus,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        PageResult<StudyRoom> response = roomService.getRoomList(campus, pageNum, pageSize);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 4.2 获取座位列表
     */
    @GetMapping("/seat/list")
    @Operation(summary = "获取座位列表", description = "匿名访问，无权限限制")
    public ApiResult<PageResult<SeatInfoResponse>> getSeatList(
            @RequestParam Integer roomId,
            @RequestParam(required = false) String seatType,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Boolean hasPower,
            @RequestParam(required = false) Boolean hasWindow,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        PageResult<SeatInfoResponse> response = roomService.getSeatList(roomId, seatType, status, hasPower, hasWindow, pageNum, pageSize);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }

    /**
     * 4.3 座位详情
     */
    @GetMapping("/seat/detail/{seatId}")
    @Operation(summary = "座位详情", description = "匿名访问，无权限限制")
    public ApiResult<SeatDetailResponse> getSeatDetail(@PathVariable Integer seatId) {
        SeatDetailResponse response = roomService.getSeatDetail(seatId);
        return ApiResult.success(MessageConstant.OPERATION_SUCCESS, response);
    }
}
