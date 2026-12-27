package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统公告表
 */
@Data
@TableName("announcement")
@Schema(description = "系统公告实体")
public class Announcement {

    @TableId(type = IdType.AUTO)
    @Schema(description = "公告ID", example = "1")
    private Long id;

    @Schema(description = "公告标题", example = "系统维护通知")
    private String title;

    @Schema(description = "公告内容", example = "系统将于今晚22:00-24:00进行维护升级...")
    private String content;

    @Schema(description = "发布时间")
    private LocalDateTime publishTime;

    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}