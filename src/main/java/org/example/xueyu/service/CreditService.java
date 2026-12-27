package org.example.xueyu.service;

import org.example.xueyu.model.entity.CreditRecord;

public interface CreditService {

    /**
     * 在当前事务内锁定用户、更新信用分并写入实际变更流水。
     *
     * @param appealableDeduction 本次扣分是否允许申诉
     */
    CreditChange changeCredit(String personId, int requestedDelta, String reason, boolean appealableDeduction);

    /**
     * 创建预约前锁定并发起人信用分，低于门槛时拒绝。
     */
    void requireReservationCredit(String personId);

    record CreditChange(int newScore, int actualDelta, CreditRecord record) {
    }
}
