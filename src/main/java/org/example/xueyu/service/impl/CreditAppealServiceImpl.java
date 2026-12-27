package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.common.result.ResultCode;
import org.example.xueyu.mapper.AdminAuditLogMapper;
import org.example.xueyu.mapper.CreditAppealMapper;
import org.example.xueyu.mapper.CreditRecordMapper;
import org.example.xueyu.mapper.UserMapper;
import org.example.xueyu.model.dto.request.admin.CreditAppealReviewRequest;
import org.example.xueyu.model.dto.request.credit.CreditAppealCreateRequest;
import org.example.xueyu.model.dto.response.admin.AdminCreditAppealResponse;
import org.example.xueyu.model.dto.response.admin.CreditAppealReviewResponse;
import org.example.xueyu.model.dto.response.credit.CreditAppealCreateResponse;
import org.example.xueyu.model.dto.response.credit.CreditAppealItemResponse;
import org.example.xueyu.model.entity.AdminAuditLog;
import org.example.xueyu.model.entity.CreditAppeal;
import org.example.xueyu.model.entity.CreditRecord;
import org.example.xueyu.model.entity.User;
import org.example.xueyu.service.CreditAppealService;
import org.example.xueyu.service.CreditService;
import org.example.xueyu.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CreditAppealServiceImpl implements CreditAppealService {

    private static final Set<String> STATUSES = Set.of("PENDING", "APPROVED", "REJECTED");

    @Autowired
    private CreditAppealMapper creditAppealMapper;

    @Autowired
    private CreditRecordMapper creditRecordMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private AdminAuditLogMapper adminAuditLogMapper;

    @Autowired
    private CreditService creditService;

    @Autowired
    private NotificationService notificationService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CreditAppealCreateResponse submit(CreditAppealCreateRequest request) {
        String personId = currentPersonId();
        CreditRecord record = creditRecordMapper.selectById(request.getCreditRecordId());
        if (record == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "信用记录不存在");
        }
        if (!personId.equals(record.getPersonId())) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "只能申诉本人的信用记录");
        }
        if (record.getChangeScore() == null || record.getChangeScore() >= 0
                || record.getCanAppeal() == null || record.getCanAppeal() != 1) {
            throw new BusinessException(ResultCode.BUSINESS_CONFLICT.getCode(), "该信用记录不可申诉");
        }

        int claimed = creditRecordMapper.update(null, new LambdaUpdateWrapper<CreditRecord>()
                .set(CreditRecord::getCanAppeal, 0)
                .eq(CreditRecord::getId, record.getId())
                .eq(CreditRecord::getPersonId, personId)
                .eq(CreditRecord::getCanAppeal, 1));
        if (claimed != 1) {
            throw new BusinessException(ResultCode.BUSINESS_CONFLICT.getCode(), "该信用记录已提交申诉");
        }

        CreditAppeal appeal = new CreditAppeal();
        appeal.setCreditRecordId(record.getId());
        appeal.setPersonId(personId);
        appeal.setAppealReason(request.getReason().trim());
        appeal.setStatus("PENDING");
        appeal.setCreateTime(LocalDateTime.now());
        try {
            creditAppealMapper.insert(appeal);
        } catch (DuplicateKeyException duplicate) {
            throw new BusinessException(ResultCode.BUSINESS_CONFLICT.getCode(), "该信用记录已提交申诉");
        }

        CreditAppealCreateResponse response = new CreditAppealCreateResponse();
        response.setAppealId(appeal.getId());
        response.setStatus(appeal.getStatus());
        return response;
    }

    @Override
    public PageResult<CreditAppealItemResponse> listMine(Integer pageNum, Integer pageSize) {
        String personId = currentPersonId();
        Page<CreditAppeal> page = creditAppealMapper.selectPage(pageOf(pageNum, pageSize),
                new LambdaQueryWrapper<CreditAppeal>()
                        .eq(CreditAppeal::getPersonId, personId)
                        .orderByDesc(CreditAppeal::getCreateTime));
        Map<Long, CreditRecord> records = recordsOf(page.getRecords());
        List<CreditAppealItemResponse> list = page.getRecords().stream().map(appeal -> {
            CreditAppealItemResponse item = new CreditAppealItemResponse();
            fillCommon(item, appeal, records.get(appeal.getCreditRecordId()));
            return item;
        }).toList();
        return pageResult(page, list);
    }

    @Override
    public PageResult<AdminCreditAppealResponse> listForAdmin(String status, Integer pageNum, Integer pageSize) {
        requireAdmin();
        if (status != null && !status.isBlank() && !STATUSES.contains(status)) {
            throw new BusinessException(ResultCode.INVALID_PARAM.getCode(), "申诉状态无效");
        }
        LambdaQueryWrapper<CreditAppeal> wrapper = new LambdaQueryWrapper<CreditAppeal>()
                .orderByDesc(CreditAppeal::getCreateTime);
        if (status != null && !status.isBlank()) {
            wrapper.eq(CreditAppeal::getStatus, status);
        }
        Page<CreditAppeal> page = creditAppealMapper.selectPage(pageOf(pageNum, pageSize), wrapper);
        Map<Long, CreditRecord> records = recordsOf(page.getRecords());
        Set<String> personIds = page.getRecords().stream().map(CreditAppeal::getPersonId).collect(Collectors.toSet());
        Map<String, User> users = personIds.isEmpty() ? Map.of() : userMapper.selectList(
                new LambdaQueryWrapper<User>().in(User::getPersonId, personIds))
                .stream().collect(Collectors.toMap(User::getPersonId, Function.identity(), (left, right) -> left));
        List<AdminCreditAppealResponse> list = page.getRecords().stream().map(appeal -> {
            AdminCreditAppealResponse item = new AdminCreditAppealResponse();
            item.setPersonId(appeal.getPersonId());
            User user = users.get(appeal.getPersonId());
            item.setRealName(user == null ? "" : user.getRealName());
            fillCommon(item, appeal, records.get(appeal.getCreditRecordId()));
            return item;
        }).toList();
        return pageResult(page, list);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CreditAppealReviewResponse review(Long appealId, CreditAppealReviewRequest request) {
        User reviewer = requireAdmin();
        CreditAppeal appeal = creditAppealMapper.selectByIdForUpdate(appealId);
        if (appeal == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "申诉不存在");
        }
        if (!"PENDING".equals(appeal.getStatus())) {
            throw new BusinessException(ResultCode.BUSINESS_CONFLICT.getCode(), "该申诉已处理");
        }
        CreditRecord original = creditRecordMapper.selectById(appeal.getCreditRecordId());
        if (original == null || original.getChangeScore() == null || original.getChangeScore() >= 0) {
            throw new BusinessException(ResultCode.BUSINESS_CONFLICT.getCode(), "该信用记录不可恢复");
        }

        appeal.setReviewerPersonId(reviewer.getPersonId());
        appeal.setReviewRemark(request.getRemark() == null ? null : request.getRemark().trim());
        appeal.setReviewTime(LocalDateTime.now());
        int newScore;
        if (Boolean.TRUE.equals(request.getApproved())) {
            CreditService.CreditChange change = creditService.changeCredit(
                    appeal.getPersonId(),
                    -original.getChangeScore(),
                    "信用申诉通过",
                    false);
            if (change.record() != null) {
                appeal.setRestoreCreditRecordId(change.record().getId());
            }
            appeal.setStatus("APPROVED");
            newScore = change.newScore();
            notificationService.create(appeal.getPersonId(), "CREDIT", "信用申诉已通过",
                    "申诉通过，信用分 +" + change.actualDelta() + "，当前 " + newScore + " 分", appeal.getId(),
                    "CREDIT_APPEAL:" + appeal.getId() + ":APPROVED:" + appeal.getPersonId());
        } else {
            appeal.setStatus("REJECTED");
            User appellant = userMapper.selectByPersonId(appeal.getPersonId());
            newScore = appellant == null || appellant.getCreditScore() == null ? 0 : appellant.getCreditScore();
            String remark = appeal.getReviewRemark() == null || appeal.getReviewRemark().isBlank()
                    ? "未说明原因" : appeal.getReviewRemark();
            notificationService.create(appeal.getPersonId(), "CREDIT", "信用申诉未通过",
                    "申诉未通过：" + remark, appeal.getId(),
                    "CREDIT_APPEAL:" + appeal.getId() + ":REJECTED:" + appeal.getPersonId());
        }
        creditAppealMapper.updateById(appeal);
        audit(reviewer, appeal);
        CreditAppealReviewResponse response = new CreditAppealReviewResponse();
        response.setAppealId(appeal.getId());
        response.setStatus(appeal.getStatus());
        response.setNewCreditScore(newScore);
        return response;
    }

    private void fillCommon(CreditAppealItemResponse item, CreditAppeal appeal, CreditRecord record) {
        item.setAppealId(appeal.getId());
        item.setCreditRecordId(appeal.getCreditRecordId());
        item.setChangeScore(record == null ? null : record.getChangeScore());
        item.setCreditReason(record == null ? "" : record.getReason());
        item.setAppealReason(appeal.getAppealReason());
        item.setStatus(appeal.getStatus());
        item.setReviewRemark(appeal.getReviewRemark());
        item.setReviewTime(appeal.getReviewTime());
        item.setCreateTime(appeal.getCreateTime());
    }

    private void fillCommon(AdminCreditAppealResponse item, CreditAppeal appeal, CreditRecord record) {
        item.setAppealId(appeal.getId());
        item.setCreditRecordId(appeal.getCreditRecordId());
        item.setChangeScore(record == null ? null : record.getChangeScore());
        item.setCreditReason(record == null ? "" : record.getReason());
        item.setAppealReason(appeal.getAppealReason());
        item.setStatus(appeal.getStatus());
        item.setReviewRemark(appeal.getReviewRemark());
        item.setReviewTime(appeal.getReviewTime());
        item.setCreateTime(appeal.getCreateTime());
    }

    private Map<Long, CreditRecord> recordsOf(List<CreditAppeal> appeals) {
        Set<Long> ids = appeals.stream().map(CreditAppeal::getCreditRecordId).collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        return creditRecordMapper.selectList(new LambdaQueryWrapper<CreditRecord>().in(CreditRecord::getId, ids))
                .stream().collect(Collectors.toMap(CreditRecord::getId, Function.identity()));
    }

    private <T> PageResult<T> pageResult(Page<?> page, List<T> list) {
        return new PageResult<>(page.getTotal(), (int) page.getPages(), (int) page.getCurrent(), (int) page.getSize(), list);
    }

    private Page<CreditAppeal> pageOf(Integer pageNum, Integer pageSize) {
        int safePageNum = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int safePageSize = pageSize == null || pageSize < 1 ? 10 : pageSize;
        return new Page<>(safePageNum, safePageSize);
    }

    private User requireAdmin() {
        User user = userMapper.selectByPersonId(currentPersonId());
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "用户不存在");
        }
        if (!"管理员".equals(user.getRole()) && !"超级管理员".equals(user.getRole())) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "权限不足：仅管理员可操作");
        }
        return user;
    }

    private void audit(User reviewer, CreditAppeal appeal) {
        AdminAuditLog log = new AdminAuditLog();
        log.setOperatorPersonId(reviewer.getPersonId());
        log.setOperatorName(reviewer.getRealName() == null ? "" : reviewer.getRealName());
        log.setAction("CREDIT_APPEAL_REVIEW");
        log.setTargetType("CREDIT_APPEAL");
        log.setTargetId(String.valueOf(appeal.getId()));
        log.setDetail(appeal.getStatus() + "，信用记录 " + appeal.getCreditRecordId());
        log.setCreateTime(LocalDateTime.now());
        adminAuditLogMapper.insert(log);
    }

    private String currentPersonId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof String personId && !personId.isBlank()) {
            return personId;
        }
        throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "未授权：用户未登录");
    }
}
