package org.example.xueyu.service;

import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.model.dto.request.admin.CreditAppealReviewRequest;
import org.example.xueyu.model.dto.request.credit.CreditAppealCreateRequest;
import org.example.xueyu.model.dto.response.admin.AdminCreditAppealResponse;
import org.example.xueyu.model.dto.response.admin.CreditAppealReviewResponse;
import org.example.xueyu.model.dto.response.credit.CreditAppealCreateResponse;
import org.example.xueyu.model.dto.response.credit.CreditAppealItemResponse;

public interface CreditAppealService {

    CreditAppealCreateResponse submit(CreditAppealCreateRequest request);

    PageResult<CreditAppealItemResponse> listMine(Integer pageNum, Integer pageSize);

    PageResult<AdminCreditAppealResponse> listForAdmin(String status, Integer pageNum, Integer pageSize);

    CreditAppealReviewResponse review(Long appealId, CreditAppealReviewRequest request);
}
