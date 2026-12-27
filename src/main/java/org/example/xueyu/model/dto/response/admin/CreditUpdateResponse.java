package org.example.xueyu.model.dto.response.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 信用分修改响应体
 */
@Data
@Schema(description = "信用分修改响应体")
public class CreditUpdateResponse {

    @Schema(description = "新信用分", example = "90")
    private Integer newCreditScore;

    @Schema(description = "更新时间", example = "2024-03-28T10:15:00")
    private LocalDateTime updateTime;
}