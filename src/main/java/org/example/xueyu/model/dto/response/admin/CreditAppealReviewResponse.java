package org.example.xueyu.model.dto.response.admin;

import lombok.Data;

@Data
public class CreditAppealReviewResponse {

    private Long appealId;
    private String status;
    private Integer newCreditScore;
}
