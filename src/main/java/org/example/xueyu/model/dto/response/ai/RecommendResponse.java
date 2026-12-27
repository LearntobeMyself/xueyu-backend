package org.example.xueyu.model.dto.response.ai;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 个性化座位推荐响应项（直接对应 Kafka 消息中的推荐座位结构）
 */
@Data
@Schema(description = "推荐座位项")
public class RecommendResponse {

    @Schema(description = "座位ID", example = "102")
    private Integer seatId;

    @Schema(description = "自习室名称", example = "静音自习室")
    private String roomName;

    @Schema(description = "自习室类型：SILENT/COMPUTER/DISCUSSION", example = "SILENT")
    private String roomType;

    @Schema(description = "匹配度（0-1之间）", example = "0.88")
    private Double matchDegree;

    @Schema(description = "推荐理由", example = "符合静音偏好、带电源")
    private String recommendReason;
}