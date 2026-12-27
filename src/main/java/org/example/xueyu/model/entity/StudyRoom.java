package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 自习室信息表
 */
@Data
@TableName("study_room")
@Schema(description = "自习室实体")
public class StudyRoom {

    @TableId(type = IdType.AUTO)
    @Schema(description = "自习室ID", example = "1")
    private Integer id;

    @Schema(description = "自习室名称", example = "静音自习室A区")
    private String roomName;

    @Schema(description = "校区名称（如：主校区）", example = "主校区")
    private String campus;

    @Schema(description = "详细地址", example = "图书馆3楼301室")
    private String address;

    @Schema(description = "开放时间", example = "08:00-22:00")
    private String openTime;

    @Schema(description = "总座位数", example = "50")
    private Integer totalSeats;

    @Schema(description = "空闲座位数", example = "20")
    private Integer freeSeats;

    @Schema(description = "座位状态：1=空闲（可预约），0=不可用", example = "1")
    private Integer status;

    @Schema(description = "自习室描述", example = "提供安静的学习环境，配备空调和WiFi")
    private String description;

    @Schema(description = "自习室类型：SILENT/COMPUTER/DISCUSSION", example = "SILENT")
    private String roomType;
}