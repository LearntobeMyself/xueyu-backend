package org.example.xueyu.service.impl;

import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.common.result.ResultCode;
import org.example.xueyu.mapper.CreditRecordMapper;
import org.example.xueyu.mapper.UserMapper;
import org.example.xueyu.model.entity.CreditRecord;
import org.example.xueyu.model.entity.User;
import org.example.xueyu.service.CreditService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class CreditServiceImpl implements CreditService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private CreditRecordMapper creditRecordMapper;

    @Value("${xueyu.credit.reservation-min-score:60}")
    private int reservationMinScore = 60;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CreditChange changeCredit(String personId, int requestedDelta, String reason, boolean appealableDeduction) {
        if (requestedDelta == 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "变更分数不能为0");
        }
        User user = userMapper.selectByPersonIdForUpdate(personId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "用户不存在");
        }

        int oldScore = user.getCreditScore() == null ? 100 : user.getCreditScore();
        int newScore = Math.max(0, oldScore + requestedDelta);
        int actualDelta = newScore - oldScore;
        user.setCreditScore(newScore);
        userMapper.updateById(user);
        if (actualDelta == 0) {
            return new CreditChange(newScore, 0, null);
        }

        CreditRecord record = new CreditRecord();
        record.setPersonId(personId);
        record.setChangeType(actualDelta > 0 ? "增加" : "扣除");
        record.setChangeScore(actualDelta);
        record.setCurrentScore(newScore);
        record.setReason(reason);
        record.setCanAppeal(appealableDeduction && actualDelta < 0 ? 1 : 0);
        record.setCreateTime(LocalDateTime.now());
        creditRecordMapper.insert(record);
        return new CreditChange(newScore, actualDelta, record);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void requireReservationCredit(String personId) {
        User user = userMapper.selectByPersonIdForUpdate(personId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "用户不存在");
        }
        int score = user.getCreditScore() == null ? 100 : user.getCreditScore();
        if (score < reservationMinScore) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(),
                    "信用分低于" + reservationMinScore + "分，暂不可创建预约");
        }
    }
}
