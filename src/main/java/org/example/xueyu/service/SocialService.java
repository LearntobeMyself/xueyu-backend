package org.example.xueyu.service;

import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.model.dto.request.social.*;
import org.example.xueyu.model.dto.response.social.*;

import java.util.List;

public interface SocialService {

    /**
     * 添加学习搭子
     */
    BuddyAddResponse addBuddy(BuddyAddRequest request);

    /**
     * 查询我的学习搭子列表（含搭子当前学习状态）
     */
    List<BuddyResponse> getBuddyList();

    /**
     * 删除学习搭子
     */
    void removeBuddy(Long buddyId);

    /**
     * 分页查询知识分享列表
     */
    PageResult<ShareResponse> getShareList(Integer pageNum, Integer pageSize);

    /**
     * 发布知识分享
     */
    ShareCreateResponse createShare(ShareCreateRequest request);

    /**
     * 点赞知识分享（一人一赞）
     */
    LikeResponse likeShare(Long shareId);

    /**
     * 查询分享的评论列表
     */
    List<ShareCommentResponse> getShareComments(Long shareId);

    /**
     * 发表分享评论
     */
    ShareCommentResponse addShareComment(Long shareId, ShareCommentRequest request);

    /**
     * 查询学习状态列表（最新50条）
     */
    List<StatusResponse> getStatusList();

    /**
     * 发布学习状态
     */
    StatusCreateResponse createStatus(StatusCreateRequest request);

    /**
     * 点赞学习状态（一人一赞）
     */
    LikeResponse likeStatus(Long statusId);
}
