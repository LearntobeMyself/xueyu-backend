package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.common.result.ResultCode;
import org.example.xueyu.mapper.ReservationMapper;
import org.example.xueyu.mapper.SeatMapper;
import org.example.xueyu.mapper.StudyRoomMapper;
import org.example.xueyu.model.dto.response.room.SeatDetailResponse;
import org.example.xueyu.model.dto.response.room.SeatInfoResponse;
import org.example.xueyu.model.entity.Reservation;
import org.example.xueyu.model.entity.Seat;
import org.example.xueyu.model.entity.StudyRoom;
import org.example.xueyu.service.RoomService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class RoomServiceImpl implements RoomService {

    @Autowired
    private StudyRoomMapper studyRoomMapper;

    @Autowired
    private SeatMapper seatMapper;

    @Autowired
    private ReservationMapper reservationMapper;

    @Override
    public PageResult<StudyRoom> getRoomList(String campus, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<StudyRoom> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StudyRoom::getCampus, campus)
               .orderByAsc(StudyRoom::getId);

        Page<StudyRoom> page = new Page<>(pageNum, pageSize);
        Page<StudyRoom> result = studyRoomMapper.selectPage(page, wrapper);

        return new PageResult<>(result.getTotal(), (int) result.getPages(), (int) result.getCurrent(), (int) result.getSize(), result.getRecords());
    }

    @Override
    public PageResult<SeatInfoResponse> getSeatList(Integer roomId, String seatType, Integer status, Boolean hasPower, Boolean hasWindow, Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<Seat> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Seat::getRoomId, roomId);

        if (seatType != null && !seatType.isEmpty()) {
            wrapper.eq(Seat::getSeatType, seatType);
        }
        if (status != null) {
            wrapper.eq(Seat::getStatus, status);
        }
        if (hasPower != null) {
            wrapper.eq(Seat::getHasPower, hasPower ? 1 : 0);
        }
        if (hasWindow != null) {
            wrapper.eq(Seat::getHasWindow, hasWindow ? 1 : 0);
        }
        wrapper.orderByAsc(Seat::getId);

        List<Seat> seats = seatMapper.selectList(wrapper);

        // 获取自习室名称
        StudyRoom room = studyRoomMapper.selectById(roomId);
        if (room == null) {
            throw new BusinessException(ResultCode.ROOM_NOT_FOUND.getCode(), ResultCode.ROOM_NOT_FOUND.getMessage());
        }
        String roomName = room.getRoomName();

        // 转换为响应DTO
        List<SeatInfoResponse> responseList = seats.stream().map(seat -> {
            SeatInfoResponse dto = new SeatInfoResponse();
            dto.setSeatId(seat.getId());
            dto.setSeatCode(seat.getSeatCode());
            dto.setRoomId(seat.getRoomId());
            dto.setRoomName(roomName);
            dto.setSeatType(seat.getSeatType());
            dto.setStatus(seat.getStatus());
            dto.setHasPower(seat.getHasPower() == 1);
            dto.setHasWindow(seat.getHasWindow() == 1);
            return dto;
        }).collect(Collectors.toList());

        // 手动分页
        int total = responseList.size();
        int fromIndex = (pageNum - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, total);
        List<SeatInfoResponse> pageList;
        if (fromIndex >= total) {
            pageList = new ArrayList<>();
        } else {
            pageList = responseList.subList(fromIndex, toIndex);
        }
        long pages = (long) Math.ceil((double) total / pageSize);

        return new PageResult<>((long) total, (int) pages, pageNum, pageSize, pageList);
    }

    @Override
    public SeatDetailResponse getSeatDetail(Integer seatId) {
        Seat seat = seatMapper.selectById(seatId);
        if (seat == null) {
            throw new BusinessException(ResultCode.SEAT_NOT_FOUND.getCode(), ResultCode.SEAT_NOT_FOUND.getMessage());
        }

        StudyRoom room = studyRoomMapper.selectById(seat.getRoomId());
        if (room == null) {
            throw new BusinessException(ResultCode.ROOM_NOT_FOUND.getCode(), ResultCode.ROOM_NOT_FOUND.getMessage());
        }

        SeatDetailResponse response = new SeatDetailResponse();
        response.setSeatId(seat.getId());
        response.setSeatCode(seat.getSeatCode());
        response.setRoomId(seat.getRoomId());
        response.setRoomName(room.getRoomName());
        response.setStatus(seat.getStatus());
        response.setHasPower(seat.getHasPower() == 1);
        response.setHasWindow(seat.getHasWindow() == 1);

        // 获取今天的预约日程
        LocalDate today = LocalDate.now();
        List<Reservation> todayReservations = reservationMapper.selectList(
                new LambdaQueryWrapper<Reservation>()
                        .eq(Reservation::getSeatId, seatId)
                        .eq(Reservation::getReserveDate, today)
                        .notIn(Reservation::getStatus, "已取消", "已爽约")
                        .orderByAsc(Reservation::getStartTime)
        );

        List<SeatDetailResponse.ScheduleItem> todaySchedule = todayReservations.stream().map(r -> {
            SeatDetailResponse.ScheduleItem item = new SeatDetailResponse.ScheduleItem();
            item.setStartTime(r.getStartTime().toString());
            item.setEndTime(r.getEndTime().toString());
            item.setStatus("reserved");
            return item;
        }).collect(Collectors.toList());

        // 获取明天的预约日程
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        List<Reservation> tomorrowReservations = reservationMapper.selectList(
                new LambdaQueryWrapper<Reservation>()
                        .eq(Reservation::getSeatId, seatId)
                        .eq(Reservation::getReserveDate, tomorrow)
                        .notIn(Reservation::getStatus, "已取消", "已爽约")
                        .orderByAsc(Reservation::getStartTime)
        );

        List<SeatDetailResponse.ScheduleItem> tomorrowSchedule = tomorrowReservations.stream().map(r -> {
            SeatDetailResponse.ScheduleItem item = new SeatDetailResponse.ScheduleItem();
            item.setStartTime(r.getStartTime().toString());
            item.setEndTime(r.getEndTime().toString());
            item.setStatus("reserved");
            return item;
        }).collect(Collectors.toList());

        response.setTodaySchedule(todaySchedule);
        response.setTomorrowSchedule(tomorrowSchedule);

        return response;
    }
}
