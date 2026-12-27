package org.example.xueyu.model.dto.response.medal;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 个人勋章列表响应体
 */
@Data
@Schema(description = "个人勋章列表响应体")
public class MedalListResponse {

    @Schema(description = "勋章列表")
    private List<MedalItem> data;

    /**
     * 勋章信息项（内部类）
     * 从MedalAssignment和Medal实体中提取并拼接
     */
    @Data
    @Schema(description = "勋章信息项")
    public static class MedalItem {

        @Schema(description = "勋章ID", example = "101")
        private Long medalId;

        @Schema(description = "勋章名称", example = "每日坚持者")
        private String medalName;

        @Schema(description = "勋章描述", example = "连续30天每日打卡")
        private String description;

        @Schema(description = "勋章图标URL", example = "https://xueyu.space/medals/daily.png")
        private String iconUrl;

        @Schema(description = "分配时间", example = "2024-03-28T11:45:00")
        private LocalDateTime assignTime;
    }
}