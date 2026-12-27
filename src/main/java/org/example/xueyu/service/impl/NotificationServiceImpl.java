package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.common.result.ResultCode;
import org.example.xueyu.mapper.NotificationMapper;
import org.example.xueyu.model.dto.response.notification.NotificationResponse;
import org.example.xueyu.model.entity.Notification;
import org.example.xueyu.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class NotificationServiceImpl implements NotificationService {

    /** 未读提醒返回上限 */
    private static final long UNREAD_LIMIT = 50;

    @Autowired
    private NotificationMapper notificationMapper;

    @Autowired
    private ObjectMapper objectMapper;

    private String getCurrentPersonId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof String personId && !personId.isBlank()) {
            return personId;
        }
        throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "未授权：用户未登录");
    }

    @Override
    public void create(String receiverPersonId, String type, String title, String content, Long relatedId) {
        create(receiverPersonId, type, title, content, relatedId, null);
    }

    @Override
    public NotificationPublication create(String receiverPersonId, String type, String title, String content,
                                          Long relatedId, String bizKey) {
        if (receiverPersonId == null || receiverPersonId.isBlank()) {
            return new NotificationPublication(null, false);
        }
        String normalizedBizKey = bizKey == null || bizKey.isBlank() ? null : bizKey;
        Notification notification = new Notification();
        notification.setPersonId(receiverPersonId);
        notification.setType(type);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setRelatedId(relatedId);
        notification.setIsRead(0);
        notification.setBizKey(normalizedBizKey);
        notification.setCreateTime(LocalDateTime.now());
        try {
            notificationMapper.insert(notification);
        } catch (DuplicateKeyException ex) {
            Notification existing = notificationMapper.selectOne(new LambdaQueryWrapper<Notification>()
                    .eq(Notification::getBizKey, normalizedBizKey));
            if (existing == null) {
                log.info("通知业务键已存在，当前事务还读不到原记录，bizKey={}", normalizedBizKey);
                return new NotificationPublication(null, false);
            }
            return new NotificationPublication(existing.getId(), false);
        }
        schedulePush(notification);
        return new NotificationPublication(notification.getId(), true);
    }

    @Override
    public long unreadCount() {
        Long count = notificationMapper.selectCount(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getPersonId, getCurrentPersonId())
                .eq(Notification::getIsRead, 0));
        return count == null ? 0 : count;
    }

    private void schedulePush(Notification notification) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    push(notification);
                }
            });
            return;
        }
        push(notification);
    }

    private void push(Notification notification) {
        try {
            WebSocketServer.sendMessageToUser(notification.getPersonId(), envelope(notification));
        } catch (Exception ex) {
            log.warn("通知已落库，实时推送失败，personId={}, notificationId={}",
                    notification.getPersonId(), notification.getId(), ex);
        }
    }

    private String envelope(Notification notification) throws JsonProcessingException {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("event", "NOTIFICATION");
        payload.put("notificationId", notification.getId());
        payload.put("type", notification.getType());
        payload.put("title", notification.getTitle());
        payload.put("content", notification.getContent());
        payload.put("relatedId", notification.getRelatedId());
        payload.put("isRead", notification.getIsRead() != null && notification.getIsRead() == 1);
        payload.put("createTime", notification.getCreateTime());
        return objectMapper.writeValueAsString(payload);
    }

    @Override
    public PageResult<NotificationResponse> list(Integer pageNum, Integer pageSize, Boolean isRead) {
        String personId = getCurrentPersonId();

        LambdaQueryWrapper<Notification> wrapper = new LambdaQueryWrapper<Notification>()
                .eq(Notification::getPersonId, personId)
                .orderByDesc(Notification::getCreateTime);
        if (isRead != null) {
            wrapper.eq(Notification::getIsRead, isRead ? 1 : 0);
        }

        Page<Notification> page = notificationMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);

        List<NotificationResponse> responseList = page.getRecords().stream().map(this::toResponse).toList();
        return new PageResult<>(
                page.getTotal(),
                (int) page.getPages(),
                (int) page.getCurrent(),
                (int) page.getSize(),
                responseList
        );
    }

    @Override
    public List<NotificationResponse> unreadList() {
        String personId = getCurrentPersonId();
        List<Notification> notifications = notificationMapper.selectList(
                new LambdaQueryWrapper<Notification>()
                        .eq(Notification::getPersonId, personId)
                        .eq(Notification::getIsRead, 0)
                        .orderByDesc(Notification::getCreateTime)
                        .last("LIMIT " + UNREAD_LIMIT)
        );
        return notifications.stream().map(this::toResponse).toList();
    }

    @Override
    public void markRead(Long notificationId) {
        String personId = getCurrentPersonId();
        Notification notification = notificationMapper.selectById(notificationId);
        if (notification == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "通知不存在");
        }
        if (!personId.equals(notification.getPersonId())) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "无权限操作该通知");
        }
        if (notification.getIsRead() != null && notification.getIsRead() == 1) {
            return; // 已读，幂等成功
        }
        notification.setIsRead(1);
        notificationMapper.updateById(notification);
    }

    private NotificationResponse toResponse(Notification notification) {
        NotificationResponse response = new NotificationResponse();
        response.setNotificationId(notification.getId());
        response.setType(notification.getType());
        response.setTitle(notification.getTitle());
        response.setContent(notification.getContent());
        response.setRelatedId(notification.getRelatedId());
        response.setIsRead(notification.getIsRead() != null && notification.getIsRead() == 1);
        response.setCreateTime(notification.getCreateTime());
        return response;
    }
}
