package org.example.xueyu.model.dto.response.userhome;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 信用分明细响应体
 */
@Data
@Schema(description = "信用分明细响应体")
public class UserCreditResponse {
    /**
     * 信用分变更记录信息
     * 从CreditRecord实体中提取
     */
        @Schema(description = "信用分记录ID", example = "101")
        private Long creditRecordId;

        @Schema(description = "变更类型：扣除/增加", example = "扣除")
        private String changeType;

        @Schema(description = "变更分数（负数为扣除，正数为增加）", example = "-5")
        private Integer changeScore;

        @Schema(description = "变更后当前分数", example = "95")
        private Integer currentScore;

        @Schema(description = "变更原因", example = "预约后未到场")
        private String reason;

        @Schema(description = "创建时间", example = "2024-03-25T14:20:00")
        private LocalDateTime createTime;

        @Schema(description = "是否可申诉：0=否，1=是", example = "true")
        private Boolean canAppeal;
}