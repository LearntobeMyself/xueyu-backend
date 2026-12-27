package org.example.xueyu.model.dto.response.social;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学习状态响应体
 */
@Data
@Schema(description = "学习状态响应体")
public class StatusResponse {

    @Schema(description = "状态ID", example = "1")
    private Long statusId;

    @Schema(description = "发布人学号", example = "2024091204005")
    private String personId;

    @Schema(description = "发布人姓名", example = "张三")
    private String realName;

    @Schema(description = "状态内容", example = "正在刷高数题")
    private String status;

    @Schema(description = "学习地点", example = "静音自习室")
    private String studyRoom;

    @Schema(description = "座位号", example = "E区-01")
    private String seatNumber;

    @Schema(description = "点赞数", example = "5")
    private Integer likeCount;

    @Schema(description = "当前用户是否已点赞", example = "false")
    private Boolean likedByMe;

    @Schema(description = "发布时间", example = "2026-09-22T09:00:00")
    private LocalDateTime createTime;
}
