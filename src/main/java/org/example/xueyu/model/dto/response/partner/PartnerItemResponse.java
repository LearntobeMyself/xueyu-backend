package org.example.xueyu.model.dto.response.partner;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 互促学习伙伴关系列表响应体
 */
@Data
@Schema(description = "互促学习伙伴关系列表响应体")
public class PartnerItemResponse {
    /**
     * 伙伴信息项
     * 从PartnerRelation、User、Todo、Reservation等实体中提取并拼接
     */
        @Schema(description = "伙伴关系ID", example = "3001")
        private Long partnerId;

        @Schema(description = "伙伴学号/工号", example = "2024091204006")
        private String partnerPersonId;

        @Schema(description = "伙伴真实姓名", example = "李四")
        private String realName;

        @Schema(description = "当前最高优先级待办事项，若无IN_PROGRESS的待办则返回null", example = "复习英语")
        private String topPriority;

        @Schema(description = "座位编号，若不在自习室则返回null", example = "E区-01")
        private String seatCode;

        @Schema(description = "自习室名称，若不在自习室则返回null", example = "静音自习室")
        private String roomName;

        @Schema(description = "建立伙伴关系时间", example = "2024-03-28T10:30:00")
        private LocalDateTime createTime;
}