package org.example.xueyu.service;

import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.model.dto.request.admin.*;
import org.example.xueyu.model.dto.response.admin.*;
import org.example.xueyu.model.entity.CreditRecord;

import java.util.List;

public interface AdminOpsService {

    AdminDashboardResponse getDashboard();

    List<AdminStatisticsItem> getStatistics(String range);

    PageResult<AdminUserResponse> getUserList(Integer pageNum, Integer pageSize, String keyword);

    AdminUserResponse getUserDetail(Long userId);

    PageResult<CreditRecord> getUserCreditRecords(Long userId, Integer pageNum, Integer pageSize);

    List<AdminRoomResponse> getRooms();

    AdminRoomResponse createRoom(AdminRoomCreateRequest request);

    AdminRoomResponse updateRoom(Integer roomId, AdminRoomUpdateRequest request);

    AdminRoomResponse updateRoomStatus(Integer roomId, AdminRoomStatusRequest request);

    List<AdminSeatResponse> getSeats(Integer roomId);

    AdminSeatResponse updateSeatStatus(Integer seatId, AdminSeatStatusRequest request);

    PageResult<AdminReservationResponse> getReservations(String status, String date, Integer pageNum, Integer pageSize);

    AdminReservationActionResponse cancelReservation(Long reserveId);

    AdminReservationActionResponse markNoShow(Long reserveId);

    void updateAnnouncement(Long announcementId, AnnouncementUpdateRequest request);

    PageResult<AdminAuditLogResponse> getAuditLogs(Integer pageNum, Integer pageSize);
}
