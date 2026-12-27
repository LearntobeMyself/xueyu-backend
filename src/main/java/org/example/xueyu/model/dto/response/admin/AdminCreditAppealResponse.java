package org.example.xueyu.model.dto.response.admin;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminCreditAppealResponse {

    private Long appealId;
    private String personId;
    private String realName;
    private Long creditRecordId;
    private Integer changeScore;
    private String creditReason;
    private String appealReason;
    private String status;
    private String reviewRemark;
    private LocalDateTime reviewTime;
    private LocalDateTime createTime;
}
