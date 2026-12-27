package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.common.result.ResultCode;
import org.example.xueyu.mapper.*;
import org.example.xueyu.model.dto.request.social.*;
import org.example.xueyu.model.dto.response.social.*;
import org.example.xueyu.model.entity.*;
import org.example.xueyu.service.SocialService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class SocialServiceImpl implements SocialService {

    private static final int STATUS_LIST_LIMIT = 50;
    private static final String AUDIT_APPROVED = "APPROVED";
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Autowired
    private BuddyMapper buddyMapper;

    @Autowired
    private ShareMapper shareMapper;

    @Autowired
    private ShareCommentMapper shareCommentMapper;

    @Autowired
    private ShareLikeMapper shareLikeMapper;

    @Autowired
    private StudyStatusMapper studyStatusMapper;

    @Autowired
    private StatusLikeMapper statusLikeMapper;

    @Autowired
    private UserMapper userMapper;

    private String getCurrentPersonId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof String personId && !personId.isBlank()) {
            return personId;
        }
        throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "未授权：用户未登录");
    }

    // ==================== 学习搭子 ====================

    @Override
    @Transactional
    public BuddyAddResponse addBuddy(BuddyAddRequest request) {
        String currentPersonId = getCurrentPersonId();
        String buddyPersonId = request.getPersonId();

        if (buddyPersonId.equals(currentPersonId)) {
            throw new BusinessException(ResultCode.INVALID_PARAM.getCode(), "不能添加自己为学习搭子");
        }
        User buddyUser = userMapper.selectByPersonId(buddyPersonId);
        if (buddyUser == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "该学号用户不存在");
        }

        Long existed = buddyMapper.selectCount(
                new LambdaQueryWrapper<Buddy>()
                        .eq(Buddy::getPersonId, currentPersonId)
                        .eq(Buddy::getBuddyPersonId, buddyPersonId));
        if (existed != null && existed > 0) {
            throw new BusinessException(ResultCode.BUSINESS_CONFLICT.getCode(), "该用户已经是你的学习搭子");
        }

        Buddy buddy = new Buddy();
        buddy.setPersonId(currentPersonId);
        buddy.setBuddyPersonId(buddyPersonId);
        buddyMapper.insert(buddy);
        return new BuddyAddResponse(buddy.getId());
    }

    @Override
    public List<BuddyResponse> getBuddyList() {
        String currentPersonId = getCurrentPersonId();
        List<Buddy> buddies = buddyMapper.selectList(
                new LambdaQueryWrapper<Buddy>()
                        .eq(Buddy::getPersonId, currentPersonId)
                        .orderByDesc(Buddy::getCreateTime));

        if (buddies.isEmpty()) {
            return List.of();
        }

        List<String> buddyPersonIds = buddies.stream()
                .map(Buddy::getBuddyPersonId)
                .distinct()
                .collect(Collectors.toList());
        Map<String, User> userMap = userMapper.selectList(
                        new LambdaQueryWrapper<User>().in(User::getPersonId, buddyPersonIds))
                .stream()
                .collect(Collectors.toMap(User::getPersonId, Function.identity(), (a, b) -> a));

        // 每个搭子的最新学习状态
        Map<String, StudyStatus> latestStatusMap = new HashMap<>();
        List<StudyStatus> statuses = studyStatusMapper.selectList(
                new LambdaQueryWrapper<StudyStatus>()
                        .in(StudyStatus::getPersonId, buddyPersonIds)
                        .orderByDesc(StudyStatus::getCreateTime));
        for (StudyStatus status : statuses) {
            latestStatusMap.putIfAbsent(status.getPersonId(), status);
        }

        return buddies.stream().map(buddy -> {
            BuddyResponse response = new BuddyResponse();
            response.setBuddyId(buddy.getId());
            response.setPersonId(buddy.getBuddyPersonId());
            response.setSinceTime(buddy.getCreateTime());

            User buddyUser = userMap.get(buddy.getBuddyPersonId());
            if (buddyUser != null) {
                response.setRealName(buddyUser.getRealName());
                response.setAvatar(buddyUser.getAvatar());
            }

            StudyStatus latest = latestStatusMap.get(buddy.getBuddyPersonId());
            if (latest != null) {
                response.setStatus(latest.getStatus());
                response.setStudyRoom(latest.getStudyRoom());
                response.setSeatNumber(latest.getSeatNumber());
            }
            return response;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void removeBuddy(Long buddyId) {
        String currentPersonId = getCurrentPersonId();
        Buddy buddy = buddyMapper.selectById(buddyId);
        if (buddy == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "学习搭子关系不存在");
        }
        if (!currentPersonId.equals(buddy.getPersonId())) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "无权限删除该搭子关系");
        }
        buddyMapper.deleteById(buddyId);
    }

    // ==================== 知识分享 ====================

    @Override
    public PageResult<ShareResponse> getShareList(Integer pageNum, Integer pageSize) {
        String currentPersonId = getCurrentPersonId();

        Page<Share> page = shareMapper.selectPage(
                new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<Share>()
                        .ne(Share::getAuditStatus, "REJECTED")
                        .orderByDesc(Share::getCreateTime));

        List<Share> records = page.getRecords();
        List<ShareResponse> responseList;
        if (records.isEmpty()) {
            responseList = List.of();
        } else {
            List<String> authorIds = records.stream()
                    .map(Share::getPersonId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());
            Map<String, User> userMap = userMapper.selectList(
                            new LambdaQueryWrapper<User>().in(User::getPersonId, authorIds))
                    .stream()
                    .collect(Collectors.toMap(User::getPersonId, Function.identity(), (a, b) -> a));

            // 当前用户点赞过的分享
            Set<Long> likedShareIds = shareLikeMapper.selectList(
                            new LambdaQueryWrapper<ShareLike>()
                                    .eq(ShareLike::getPersonId, currentPersonId)
                                    .in(ShareLike::getShareId,
                                            records.stream().map(Share::getId).collect(Collectors.toList())))
                    .stream()
                    .map(ShareLike::getShareId)
                    .collect(Collectors.toSet());

            responseList = records.stream()
                    .map(share -> toShareResponse(share, userMap, likedShareIds.contains(share.getId())))
                    .collect(Collectors.toList());
        }

        return new PageResult<>(
                page.getTotal(),
                (int) page.getPages(),
                (int) page.getCurrent(),
                (int) page.getSize(),
                responseList
        );
    }

    private ShareResponse toShareResponse(Share share, Map<String, User> userMap, boolean likedByMe) {
        ShareResponse response = new ShareResponse();
        response.setShareId(share.getId());
        response.setPersonId(share.getPersonId());
        response.setTitle(share.getTitle());
        response.setContent(share.getContent());
        response.setType(share.getType());
        response.setTags(parseTags(share.getTags()));
        response.setLikeCount(share.getLikeCount() == null ? 0 : share.getLikeCount());
        response.setCommentCount(share.getCommentCount() == null ? 0 : share.getCommentCount());
        response.setLikedByMe(likedByMe);
        response.setAuditStatus(share.getAuditStatus());
        response.setCreateTime(share.getCreateTime());

        User author = userMap.get(share.getPersonId());
        response.setRealName(author == null ? "" : author.getRealName());
        return response;
    }

    private List<String> parseTags(String tagsJson) {
        if (tagsJson == null || tagsJson.isBlank()) {
            return List.of();
        }
        try {
            List<String> tags = OBJECT_MAPPER.readValue(tagsJson, new TypeReference<List<String>>() {});
            return tags == null ? List.of() : tags;
        } catch (Exception e) {
            return List.of();
        }
    }

    @Override
    @Transactional
    public ShareCreateResponse createShare(ShareCreateRequest request) {
        String currentPersonId = getCurrentPersonId();

        Share share = new Share();
        share.setPersonId(currentPersonId);
        share.setTitle(request.getTitle());
        share.setContent(request.getContent());
        share.setType(request.getType() == null || request.getType().isBlank() ? "EXPERIENCE" : request.getType());
        share.setTags(formatTags(request.getTags()));
        share.setLikeCount(0);
        share.setCommentCount(0);
        // 内容审核流程暂未接入，发布即通过；接入审核后改为 PENDING
        share.setAuditStatus(AUDIT_APPROVED);
        shareMapper.insert(share);
        return new ShareCreateResponse(share.getId());
    }

    private String formatTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return "[]";
        }
        try {
            return OBJECT_MAPPER.writeValueAsString(tags);
        } catch (Exception e) {
            return "[]";
        }
    }

    @Override
    @Transactional
    public LikeResponse likeShare(Long shareId) {
        String currentPersonId = getCurrentPersonId();

        Share share = shareMapper.selectById(shareId);
        if (share == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "分享不存在");
        }

        Long existed = shareLikeMapper.selectCount(
                new LambdaQueryWrapper<ShareLike>()
                        .eq(ShareLike::getShareId, shareId)
                        .eq(ShareLike::getPersonId, currentPersonId));
        if (existed != null && existed > 0) {
            throw new BusinessException(ResultCode.BUSINESS_CONFLICT.getCode(), "已点赞过该分享");
        }

        ShareLike like = new ShareLike();
        like.setShareId(shareId);
        like.setPersonId(currentPersonId);
        shareLikeMapper.insert(like);

        share.setLikeCount((share.getLikeCount() == null ? 0 : share.getLikeCount()) + 1);
        shareMapper.updateById(share);
        return new LikeResponse(share.getLikeCount());
    }

    @Override
    public List<ShareCommentResponse> getShareComments(Long shareId) {
        if (shareMapper.selectById(shareId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "分享不存在");
        }

        List<ShareComment> comments = shareCommentMapper.selectList(
                new LambdaQueryWrapper<ShareComment>()
                        .eq(ShareComment::getShareId, shareId)
                        .ne(ShareComment::getAuditStatus, "REJECTED")
                        .orderByAsc(ShareComment::getCreateTime));

        if (comments.isEmpty()) {
            return List.of();
        }
        Map<String, User> userMap = getUserMap(comments.stream()
                .map(ShareComment::getPersonId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList()));

        return comments.stream().map(comment -> {
            ShareCommentResponse response = new ShareCommentResponse();
            response.setCommentId(comment.getId());
            response.setShareId(comment.getShareId());
            response.setPersonId(comment.getPersonId());
            response.setContent(comment.getContent());
            response.setCreateTime(comment.getCreateTime());
            User commenter = userMap.get(comment.getPersonId());
            response.setRealName(commenter == null ? "" : commenter.getRealName());
            return response;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ShareCommentResponse addShareComment(Long shareId, ShareCommentRequest request) {
        String currentPersonId = getCurrentPersonId();

        Share share = shareMapper.selectById(shareId);
        if (share == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "分享不存在");
        }

        ShareComment comment = new ShareComment();
        comment.setShareId(shareId);
        comment.setPersonId(currentPersonId);
        comment.setContent(request.getContent());
        comment.setAuditStatus(AUDIT_APPROVED);
        shareCommentMapper.insert(comment);

        share.setCommentCount((share.getCommentCount() == null ? 0 : share.getCommentCount()) + 1);
        shareMapper.updateById(share);

        ShareCommentResponse response = new ShareCommentResponse();
        response.setCommentId(comment.getId());
        response.setShareId(shareId);
        response.setPersonId(currentPersonId);
        response.setContent(request.getContent());
        response.setCreateTime(comment.getCreateTime());
        User commenter = userMapper.selectByPersonId(currentPersonId);
        response.setRealName(commenter == null ? "" : commenter.getRealName());
        return response;
    }

    // ==================== 学习状态 ====================

    @Override
    public List<StatusResponse> getStatusList() {
        String currentPersonId = getCurrentPersonId();

        List<StudyStatus> statuses = studyStatusMapper.selectList(
                new LambdaQueryWrapper<StudyStatus>()
                        .ne(StudyStatus::getAuditStatus, "REJECTED")
                        .orderByDesc(StudyStatus::getCreateTime)
                        .last("LIMIT " + STATUS_LIST_LIMIT));

        if (statuses.isEmpty()) {
            return List.of();
        }

        Map<String, User> userMap = getUserMap(statuses.stream()
                .map(StudyStatus::getPersonId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList()));

        Set<Long> likedStatusIds = statusLikeMapper.selectList(
                        new LambdaQueryWrapper<StatusLike>()
                                .eq(StatusLike::getPersonId, currentPersonId)
                                .in(StatusLike::getStatusId,
                                        statuses.stream().map(StudyStatus::getId).collect(Collectors.toList())))
                .stream()
                .map(StatusLike::getStatusId)
                .collect(Collectors.toSet());

        return statuses.stream().map(status -> {
            StatusResponse response = new StatusResponse();
            response.setStatusId(status.getId());
            response.setPersonId(status.getPersonId());
            response.setStatus(status.getStatus());
            response.setStudyRoom(status.getStudyRoom());
            response.setSeatNumber(status.getSeatNumber());
            response.setLikeCount(status.getLikeCount() == null ? 0 : status.getLikeCount());
            response.setLikedByMe(likedStatusIds.contains(status.getId()));
            response.setCreateTime(status.getCreateTime());

            User publisher = userMap.get(status.getPersonId());
            response.setRealName(publisher == null ? "" : publisher.getRealName());
            return response;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public StatusCreateResponse createStatus(StatusCreateRequest request) {
        String currentPersonId = getCurrentPersonId();

        StudyStatus status = new StudyStatus();
        status.setPersonId(currentPersonId);
        status.setStatus(request.getStatus());
        status.setStudyRoom(request.getStudyRoom());
        status.setSeatNumber(request.getSeatNumber());
        status.setLikeCount(0);
        status.setAuditStatus(AUDIT_APPROVED);
        studyStatusMapper.insert(status);
        return new StatusCreateResponse(status.getId());
    }

    @Override
    @Transactional
    public LikeResponse likeStatus(Long statusId) {
        String currentPersonId = getCurrentPersonId();

        StudyStatus status = studyStatusMapper.selectById(statusId);
        if (status == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "学习状态不存在");
        }

        Long existed = statusLikeMapper.selectCount(
                new LambdaQueryWrapper<StatusLike>()
                        .eq(StatusLike::getStatusId, statusId)
                        .eq(StatusLike::getPersonId, currentPersonId));
        if (existed != null && existed > 0) {
            throw new BusinessException(ResultCode.BUSINESS_CONFLICT.getCode(), "已点赞过该状态");
        }

        StatusLike like = new StatusLike();
        like.setStatusId(statusId);
        like.setPersonId(currentPersonId);
        statusLikeMapper.insert(like);

        status.setLikeCount((status.getLikeCount() == null ? 0 : status.getLikeCount()) + 1);
        studyStatusMapper.updateById(status);
        return new LikeResponse(status.getLikeCount());
    }

    private Map<String, User> getUserMap(List<String> personIds) {
        if (personIds == null || personIds.isEmpty()) {
            return Map.of();
        }
        return userMapper.selectList(new LambdaQueryWrapper<User>().in(User::getPersonId, personIds))
                .stream()
                .collect(Collectors.toMap(User::getPersonId, Function.identity(), (a, b) -> a));
    }
}
