package org.example.xueyu.model.dto.response.medal;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 勋章详情响应体
 */
@Data
@Schema(description = "勋章详情响应体")
public class MedalDetailResponse {

    @Schema(description = "勋章ID", example = "101")
    private Long medalId;

    @Schema(description = "勋章名称", example = "每日坚持者")
    private String medalName;

    @Schema(description = "勋章描述", example = "连续30天每日打卡")
    private String description;

    @Schema(description = "勋章图标URL", example = "https://xueyu.space/medals/daily.png")
    private String iconUrl;

    @Schema(description = "获取条件列表", example = "[\"连续30天每日学习打卡\", \"无预约取消记录\"]")
    private List<String> requirements;
}