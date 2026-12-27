package org.example.xueyu.model.dto.response.social;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学习搭子响应体
 */
@Data
@Schema(description = "学习搭子响应体")
public class BuddyResponse {

    @Schema(description = "搭子关系ID", example = "1")
    private Long buddyId;

    @Schema(description = "搭子学号", example = "2024091204006")
    private String personId;

    @Schema(description = "搭子姓名", example = "李四")
    private String realName;

    @Schema(description = "搭子头像URL", example = "/api/uploads/avatar_x.png")
    private String avatar;

    @Schema(description = "搭子当前学习状态（无则为空闲）", example = "正在刷高数题")
    private String status;

    @Schema(description = "学习地点", example = "静音自习室")
    private String studyRoom;

    @Schema(description = "座位号", example = "E区-01")
    private String seatNumber;

    @Schema(description = "成为搭子的时间", example = "2026-09-01T10:00:00")
    private LocalDateTime sinceTime;
}
