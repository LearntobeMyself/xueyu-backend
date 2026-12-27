package org.example.xueyu.model.dto.response.credit;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Schema(description = "我的信用申诉")
public class CreditAppealItemResponse {

    private Long appealId;
    private Long creditRecordId;
    private Integer changeScore;
    private String creditReason;
    private String appealReason;
    private String status;
    private String reviewRemark;
    private LocalDateTime reviewTime;
    private LocalDateTime createTime;
}
