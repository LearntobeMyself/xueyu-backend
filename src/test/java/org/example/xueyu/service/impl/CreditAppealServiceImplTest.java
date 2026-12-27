package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.mapper.AdminAuditLogMapper;
import org.example.xueyu.mapper.CreditAppealMapper;
import org.example.xueyu.mapper.CreditRecordMapper;
import org.example.xueyu.mapper.UserMapper;
import org.example.xueyu.model.dto.request.admin.CreditAppealReviewRequest;
import org.example.xueyu.model.dto.request.credit.CreditAppealCreateRequest;
import org.example.xueyu.model.entity.CreditAppeal;
import org.example.xueyu.model.entity.CreditRecord;
import org.example.xueyu.model.entity.User;
import org.example.xueyu.service.CreditService;
import org.example.xueyu.service.NotificationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreditAppealServiceImplTest {

    @Mock
    private CreditAppealMapper creditAppealMapper;

    @Mock
    private CreditRecordMapper creditRecordMapper;

    @Mock
    private UserMapper userMapper;

    @Mock
    private AdminAuditLogMapper adminAuditLogMapper;

    @Mock
    private CreditService creditService;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private CreditAppealServiceImpl service;

    @BeforeEach
    void initTables() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, CreditRecord.class);
        TableInfoHelper.initTableInfo(assistant, CreditAppeal.class);
        TableInfoHelper.initTableInfo(assistant, User.class);
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void cannotAppealAnotherUsersRecord() {
        login("2024091204005");
        when(creditRecordMapper.selectById(8L)).thenReturn(record("2024091204006", -5, 1));

        BusinessException exception = assertThrows(BusinessException.class, () -> service.submit(request()));

        assertEquals(403, exception.getCode());
        verify(creditAppealMapper, never()).insert(any(CreditAppeal.class));
    }

    @Test
    void recordThatCannotAppealIsRejected() {
        login("2024091204005");
        when(creditRecordMapper.selectById(8L)).thenReturn(record("2024091204005", -5, 0));

        BusinessException exception = assertThrows(BusinessException.class, () -> service.submit(request()));

        assertEquals(409, exception.getCode());
        assertEquals("该信用记录不可申诉", exception.getMessage());
    }

    @Test
    void duplicateAppealReturnsConflict() {
        login("2024091204005");
        when(creditRecordMapper.selectById(8L)).thenReturn(record("2024091204005", -5, 1));
        when(creditRecordMapper.update(any(), any())).thenReturn(1);
        when(creditAppealMapper.insert(any(CreditAppeal.class))).thenThrow(new DuplicateKeyException("duplicate"));

        BusinessException exception = assertThrows(BusinessException.class, () -> service.submit(request()));

        assertEquals("该信用记录已提交申诉", exception.getMessage());
    }

    @Test
    void approvalRestoresOriginalDeductionAndNotifies() {
        login("2024091204007");
        when(userMapper.selectByPersonId("2024091204007")).thenReturn(admin());
        CreditAppeal appeal = pendingAppeal();
        when(creditAppealMapper.selectByIdForUpdate(1L)).thenReturn(appeal);
        when(creditRecordMapper.selectById(8L)).thenReturn(record("2024091204005", -5, 0));
        CreditRecord restore = new CreditRecord();
        restore.setId(9L);
        when(creditService.changeCredit("2024091204005", 5, "信用申诉通过", false))
                .thenReturn(new CreditService.CreditChange(100, 5, restore));

        var response = service.review(1L, review(true));

        assertEquals("APPROVED", response.getStatus());
        assertEquals(100, response.getNewCreditScore());
        assertEquals(9L, appeal.getRestoreCreditRecordId());
        verify(notificationService).create(eq("2024091204005"), eq("CREDIT"), eq("信用申诉已通过"), any(), eq(1L),
                eq("CREDIT_APPEAL:1:APPROVED:2024091204005"));
    }

    @Test
    void rejectionDoesNotChangeCredit() {
        login("2024091204007");
        when(userMapper.selectByPersonId("2024091204007")).thenReturn(admin());
        when(creditAppealMapper.selectByIdForUpdate(1L)).thenReturn(pendingAppeal());
        when(creditRecordMapper.selectById(8L)).thenReturn(record("2024091204005", -5, 0));
        User appellant = new User();
        appellant.setPersonId("2024091204005");
        appellant.setCreditScore(95);
        when(userMapper.selectByPersonId("2024091204005")).thenReturn(appellant);

        var response = service.review(1L, review(false));

        assertEquals("REJECTED", response.getStatus());
        assertEquals(95, response.getNewCreditScore());
        verify(creditService, never()).changeCredit(any(), org.mockito.ArgumentMatchers.anyInt(), any(), org.mockito.ArgumentMatchers.anyBoolean());
    }

    @Test
    void processedAppealCannotBeReviewedAgain() {
        login("2024091204007");
        when(userMapper.selectByPersonId("2024091204007")).thenReturn(admin());
        CreditAppeal appeal = pendingAppeal();
        appeal.setStatus("APPROVED");
        when(creditAppealMapper.selectByIdForUpdate(1L)).thenReturn(appeal);

        BusinessException exception = assertThrows(BusinessException.class, () -> service.review(1L, review(true)));

        assertEquals("该申诉已处理", exception.getMessage());
        verify(creditService, never()).changeCredit(any(), org.mockito.ArgumentMatchers.anyInt(), any(), org.mockito.ArgumentMatchers.anyBoolean());
    }

    @Test
    void notificationFailurePropagates() {
        login("2024091204007");
        when(userMapper.selectByPersonId("2024091204007")).thenReturn(admin());
        when(creditAppealMapper.selectByIdForUpdate(1L)).thenReturn(pendingAppeal());
        when(creditRecordMapper.selectById(8L)).thenReturn(record("2024091204005", -5, 0));
        when(creditService.changeCredit("2024091204005", 5, "信用申诉通过", false))
                .thenReturn(new CreditService.CreditChange(100, 5, new CreditRecord()));
        doThrow(new IllegalStateException("notify down")).when(notificationService)
                .create(any(), any(), any(), any(), anyLong(), any());

        assertThrows(IllegalStateException.class, () -> service.review(1L, review(true)));
    }

    private void login(String personId) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(personId, null));
    }

    private CreditAppealCreateRequest request() {
        CreditAppealCreateRequest request = new CreditAppealCreateRequest();
        request.setCreditRecordId(8L);
        request.setReason("实际已到场");
        return request;
    }

    private CreditAppealReviewRequest review(boolean approved) {
        CreditAppealReviewRequest request = new CreditAppealReviewRequest();
        request.setApproved(approved);
        request.setRemark("审核说明");
        return request;
    }

    private CreditRecord record(String personId, int delta, int canAppeal) {
        CreditRecord record = new CreditRecord();
        record.setId(8L);
        record.setPersonId(personId);
        record.setChangeScore(delta);
        record.setCanAppeal(canAppeal);
        return record;
    }

    private CreditAppeal pendingAppeal() {
        CreditAppeal appeal = new CreditAppeal();
        appeal.setId(1L);
        appeal.setCreditRecordId(8L);
        appeal.setPersonId("2024091204005");
        appeal.setStatus("PENDING");
        return appeal;
    }

    private User admin() {
        User user = new User();
        user.setPersonId("2024091204007");
        user.setRealName("管理员");
        user.setRole("管理员");
        return user;
    }
}
