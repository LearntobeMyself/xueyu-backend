package org.example.xueyu.service;

import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.model.dto.response.notification.NotificationResponse;

import java.util.List;

public interface NotificationService {

    /**
     * 创建站内通知。普通通知不传业务键，重复调用会各写一行。
     */
    void create(String receiverPersonId, String type, String title, String content, Long relatedId);

    /**
     * 创建通知。bizKey 非空时按唯一键幂等：已存在则返回原通知且不再推送。
     */
    NotificationPublication create(String receiverPersonId, String type, String title, String content,
                                   Long relatedId, String bizKey);

    /**
     * 当前用户未读通知总数，不受列表条数上限限制。
     */
    long unreadCount();

    record NotificationPublication(Long notificationId, boolean created) {}

    /**
     * 分页查询当前用户的通知列表（可选按已读过滤）
     */
    PageResult<NotificationResponse> list(Integer pageNum, Integer pageSize, Boolean isRead);

    /**
     * 查询当前用户的未读提醒（最新50条）
     */
    List<NotificationResponse> unreadList();

    /**
     * 标记单条通知为已读（仅限本人）
     */
    void markRead(Long notificationId);
}
