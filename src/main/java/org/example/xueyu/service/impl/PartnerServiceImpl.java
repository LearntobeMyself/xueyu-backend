package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.common.result.ResultCode;
import org.example.xueyu.mapper.*;
import org.example.xueyu.model.dto.request.partner.PartnerReminderRequest;
import org.example.xueyu.model.dto.request.partner.PartnerRequest;
import org.example.xueyu.model.dto.request.partner.PartnerStatusRequest;
import org.example.xueyu.model.dto.response.partner.*;
import org.example.xueyu.model.entity.*;
import org.example.xueyu.service.NotificationService;
import org.example.xueyu.service.PartnerService;
import org.example.xueyu.service.impl.PointsServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class PartnerServiceImpl implements PartnerService {
    
    @Autowired
    private PartnerRequestMapper partnerRequestMapper;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private PartnerRelationMapper partnerRelationMapper;
    
    @Autowired
    private PartnerReminderMapper partnerReminderMapper;
    
    @Autowired
    private UserMapper userMapper;
    
    @Autowired
    private TodoMapper todoMapper;
    
    @Autowired
    private ReservationMapper reservationMapper;
    
    @Autowired
    private SeatMapper seatMapper;
    
    @Autowired
    private StudyRoomMapper studyRoomMapper;

    @Autowired
    private PointsServiceImpl pointsService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PartnerResponse sendPartnerRequest(PartnerRequest request) {
        // 1. 获取当前用户personId
        String currentPersonId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        
        // 2. 校验不能向自己发送请求
        if (currentPersonId.equals(request.getTargetPersonId())) {
            throw new BusinessException(ResultCode.BUSINESS_CONFLICT.getCode(), "不能向自己发送伙伴请求");
        }
        
        // 3. 校验目标用户是否存在
        User targetUser = userMapper.selectByPersonId(request.getTargetPersonId());
        if (targetUser == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "目标用户不存在");
        }
        
        // 4. 查询该方向的历史请求记录。
        //    表 partner_request 上有唯一键 uk_sender_target(sender_person_id, target_person_id)，
        //    同一对用户同一方向只会存在一条记录，因此必须复用而不是直接 insert，
        //    否则重复发起会抛 DuplicateKeyException 落到 500。
        LambdaQueryWrapper<org.example.xueyu.model.entity.PartnerRequest> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(org.example.xueyu.model.entity.PartnerRequest::getSenderPersonId, currentPersonId)
               .eq(org.example.xueyu.model.entity.PartnerRequest::getTargetPersonId, request.getTargetPersonId());
        org.example.xueyu.model.entity.PartnerRequest existing = partnerRequestMapper.selectOne(wrapper);

        org.example.xueyu.model.entity.PartnerRequest partnerRequest;
        if (existing != null) {
            if ("PENDING".equals(existing.getStatus())) {
                throw new BusinessException(ResultCode.BUSINESS_CONFLICT.getCode(), "已存在待处理的伙伴请求，请勿重复发送");
            }
            if ("ACCEPTED".equals(existing.getStatus())) {
                throw new BusinessException(ResultCode.BUSINESS_CONFLICT.getCode(), "你们已经是学习伙伴");
            }
            // 之前被拒绝：复用原记录重新发起（文档规定仅“已有待处理请求”才拦截）
            existing.setStatus("PENDING");
            existing.setUpdateTime(LocalDateTime.now());
            partnerRequestMapper.updateById(existing);
            partnerRequest = existing;
        } else {
            partnerRequest = new org.example.xueyu.model.entity.PartnerRequest();
            partnerRequest.setSenderPersonId(currentPersonId);
            partnerRequest.setTargetPersonId(request.getTargetPersonId());
            partnerRequest.setStatus("PENDING");
            partnerRequestMapper.insert(partnerRequest);
        }

        // 5.1 写入站内通知（接收方）。实时推送由通知服务在提交后统一发出。
        notificationService.create(request.getTargetPersonId(), "PARTNER_REQUEST",
                "收到伙伴申请", "用户 " + currentPersonId + " 向你发起互促学习伙伴申请", partnerRequest.getId(),
                "PARTNER_REQUEST:" + partnerRequest.getId() + ":" + request.getTargetPersonId());

        // 6. 构建响应
        PartnerResponse response = new PartnerResponse();
        response.setRequestId(partnerRequest.getId());
        response.setTargetPersonId(partnerRequest.getTargetPersonId());
        response.setStatus(partnerRequest.getStatus());
        response.setCreateTime(partnerRequest.getCreateTime());
        return response;
    }

    @Override
    public PageResult<org.example.xueyu.model.entity.PartnerRequest> getPartnerRequestList(String status, Integer pageNum, Integer pageSize) {
        // 1. 获取当前用户personId
        String currentPersonId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        
        // 2. 构建查询条件（只能看到targetPersonId是自己的请求）
        LambdaQueryWrapper<org.example.xueyu.model.entity.PartnerRequest> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(org.example.xueyu.model.entity.PartnerRequest::getTargetPersonId, currentPersonId);
        
        // 如果指定了状态，添加状态过滤
        if (status != null && !status.isEmpty()) {
            wrapper.eq(org.example.xueyu.model.entity.PartnerRequest::getStatus, status);
        }
        
        wrapper.orderByDesc(org.example.xueyu.model.entity.PartnerRequest::getCreateTime);
        
        // 3. 分页查询
        Page<org.example.xueyu.model.entity.PartnerRequest> page = new Page<>(pageNum, pageSize);
        Page<org.example.xueyu.model.entity.PartnerRequest> result = partnerRequestMapper.selectPage(page, wrapper);
        
        // 4. 返回分页结果（直接返回Entity）
        return new PageResult<>(result.getTotal(), (int) result.getPages(), (int) result.getCurrent(), (int) result.getSize(), result.getRecords());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PartnerStatusResponse handlePartnerRequest(Integer requestId, PartnerStatusRequest request) {
        // 1. 获取当前用户personId
        String currentPersonId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        
        // 2. 查询伙伴请求
        org.example.xueyu.model.entity.PartnerRequest partnerRequest = partnerRequestMapper.selectById(requestId);
        if (partnerRequest == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "伙伴请求不存在");
        }
        
        // 3. 校验是否为接收方（只有接收方可以处理）
        if (!partnerRequest.getTargetPersonId().equals(currentPersonId)) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "无权处理此请求");
        }
        
        // 4. 校验请求状态（只能处理待处理的请求）
        if (!"PENDING".equals(partnerRequest.getStatus())) {
            throw new BusinessException(ResultCode.BUSINESS_CONFLICT.getCode(), "该请求已被处理");
        }
        
        // 5. 更新请求状态
        String action = request.getAction();
        partnerRequest.setStatus("ACCEPT".equals(action) ? "ACCEPTED" : "REJECTED");
        partnerRequest.setUpdateTime(LocalDateTime.now());
        partnerRequestMapper.updateById(partnerRequest);
        
        // 6. 如果同意，创建伙伴关系（双向记录）
        PartnerStatusResponse response = new PartnerStatusResponse();
        response.setStatus(partnerRequest.getStatus());
        response.setUpdateTime(partnerRequest.getUpdateTime());
        
        if ("ACCEPT".equals(action)) {
            // 创建双向伙伴关系
            PartnerRelation relation1 = new PartnerRelation();
            relation1.setPersonId(currentPersonId);
            relation1.setPartnerPersonId(partnerRequest.getSenderPersonId());
            partnerRelationMapper.insert(relation1);
            
            PartnerRelation relation2 = new PartnerRelation();
            relation2.setPersonId(partnerRequest.getSenderPersonId());
            relation2.setPartnerPersonId(currentPersonId);
            partnerRelationMapper.insert(relation2);
            
            response.setPartnerId(relation1.getId());

            // 初始化伙伴积分记录
            pointsService.initializePartnerRanking(relation1.getId(), currentPersonId, partnerRequest.getSenderPersonId());

            // 通知发起方：申请已通过
            notificationService.create(partnerRequest.getSenderPersonId(), "PARTNER_REQUEST",
                    "伙伴申请已通过", "用户 " + currentPersonId + " 已同意你的互促学习伙伴申请", relation1.getId(),
                    "PARTNER_REQUEST:" + requestId + ":" + partnerRequest.getSenderPersonId());
        }
        
        return response;
    }

    @Override
    public PageResult<PartnerItemResponse> getPartnerList(Integer pageNum, Integer pageSize) {
        // 1. 获取当前用户personId
        String currentPersonId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        
        // 2. 查询当前用户的伙伴关系列表
        LambdaQueryWrapper<PartnerRelation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PartnerRelation::getPersonId, currentPersonId)
               .orderByDesc(PartnerRelation::getCreateTime);
        
        Page<PartnerRelation> page = new Page<>(pageNum, pageSize);
        Page<PartnerRelation> result = partnerRelationMapper.selectPage(page, wrapper);
        
        // 3. 转换为响应DTO，并填充伙伴的详细信息
        List<PartnerItemResponse> responseList = result.getRecords().stream().map(relation -> {
            PartnerItemResponse dto = new PartnerItemResponse();
            dto.setPartnerId(relation.getId());
            dto.setPartnerPersonId(relation.getPartnerPersonId());
            dto.setCreateTime(relation.getCreateTime());
            
            // 获取伙伴的用户信息
            User partnerUser = userMapper.selectByPersonId(relation.getPartnerPersonId());
            if (partnerUser != null) {
                dto.setRealName(partnerUser.getRealName());
            }
            
            // 获取伙伴的最高优先级待办事项（IN_PROGRESS状态）
            LambdaQueryWrapper<Todo> todoWrapper = new LambdaQueryWrapper<>();
            todoWrapper.eq(Todo::getPersonId, relation.getPartnerPersonId())
                      .eq(Todo::getStatus, "IN_PROGRESS")
                      .orderByAsc(Todo::getPriority) // HIGH > MEDIUM > LOW
                      .last("LIMIT 1");
            Todo topTodo = todoMapper.selectOne(todoWrapper);
            if (topTodo != null) {
                dto.setTopPriority(topTodo.getTitle());
            } else {
                dto.setTopPriority(null);
            }
            
            // 获取伙伴当前的座位信息（查询今天有签到但未签退的预约）
            LambdaQueryWrapper<Reservation> reservationWrapper = new LambdaQueryWrapper<>();
            reservationWrapper.eq(Reservation::getPersonId, relation.getPartnerPersonId())
                            .eq(Reservation::getReserveDate, java.time.LocalDate.now())
                            .eq(Reservation::getStatus, "进行中")
                            .isNotNull(Reservation::getCheckInTime)
                            .isNull(Reservation::getCheckOutTime)
                            .last("LIMIT 1");
            Reservation activeReservation = reservationMapper.selectOne(reservationWrapper);
            
            if (activeReservation != null && activeReservation.getSeatId() != null) {
                Seat seat = seatMapper.selectById(activeReservation.getSeatId());
                if (seat != null) {
                    dto.setSeatCode(seat.getSeatCode());
                    StudyRoom room = studyRoomMapper.selectById(seat.getRoomId());
                    if (room != null) {
                        dto.setRoomName(room.getRoomName());
                    }
                }
            } else {
                dto.setSeatCode(null);
                dto.setRoomName(null);
            }
            
            return dto;
        }).collect(Collectors.toList());
        
        return new PageResult<>(result.getTotal(), (int) result.getPages(), (int) result.getCurrent(), (int) result.getSize(), responseList);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deletePartner(Integer partnerId) {
        // 1. 获取当前用户personId
        String currentPersonId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        
        // 2. 查询伙伴关系
        PartnerRelation relation = partnerRelationMapper.selectById(partnerId);
        if (relation == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "伙伴关系不存在");
        }
        
        // 3. 校验是否为当前用户的伙伴关系
        if (!relation.getPersonId().equals(currentPersonId)) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "无权删除此伙伴关系");
        }
        
        // 4. 删除双向伙伴关系
        // 删除当前用户->伙伴的记录
        partnerRelationMapper.deleteById(partnerId);
        
        // 删除伙伴->当前用户的记录
        LambdaQueryWrapper<PartnerRelation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PartnerRelation::getPersonId, relation.getPartnerPersonId())
               .eq(PartnerRelation::getPartnerPersonId, currentPersonId);
        partnerRelationMapper.delete(wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PartnerReminderResponse sendReminder(Integer partnerId, PartnerReminderRequest request) {
        // 1. 获取当前用户personId
        String currentPersonId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        
        // 2. 查询伙伴关系
        PartnerRelation relation = partnerRelationMapper.selectById(partnerId);
        if (relation == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "伙伴关系不存在");
        }
        
        // 3. 校验是否为当前用户的伙伴关系
        if (!relation.getPersonId().equals(currentPersonId)) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "无权通过此伙伴关系发送提醒");
        }
        
        // 4. 创建学习提醒记录
        PartnerReminder reminder = new PartnerReminder();
        reminder.setPartnerId(partnerId.longValue());
        reminder.setSenderPersonId(currentPersonId);
        reminder.setReceiverPersonId(relation.getPartnerPersonId());
        reminder.setContent(request.getReminderContent());
        reminder.setSentTime(LocalDateTime.now()); // 手动设置发送时间
        
        partnerReminderMapper.insert(reminder);
        
        // 5. 构建响应
        PartnerReminderResponse response = new PartnerReminderResponse();
        response.setReminderId(reminder.getId());
        response.setSentTime(reminder.getSentTime());

        // 6. 先落库，提交后再按统一通知消息推送
        notificationService.create(relation.getPartnerPersonId(), "PARTNER_REMINDER",
                "收到学习提醒", request.getReminderContent(), reminder.getId(),
                "PARTNER_REMINDER:" + reminder.getId() + ":" + relation.getPartnerPersonId());
        return response;
    }

    @Override
    public PartnerReminderListResponse getReminderList() {
        // 1. 获取当前用户personId
        String currentPersonId = (String) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        
        // 2. 查询发送给当前用户的所有提醒消息
        LambdaQueryWrapper<PartnerReminder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PartnerReminder::getReceiverPersonId, currentPersonId)
               .orderByDesc(PartnerReminder::getSentTime);
        
        List<PartnerReminder> reminders = partnerReminderMapper.selectList(wrapper);
        
        // 3. 构建响应
        PartnerReminderListResponse response = new PartnerReminderListResponse();
        response.setData(reminders);
        
        return response;
    }
}
