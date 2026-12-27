package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 勋章配置表
 */
@Data
@TableName("medal")
@Schema(description = "勋章实体")
public class Medal {

    @TableId(type = IdType.AUTO)
    @Schema(description = "勋章ID", example = "1")
    private Long id;

    @Schema(description = "勋章名称", example = "学习达人")
    private String medalName;

    @Schema(description = "勋章描述", example = "累计学习时长达到100小时")
    private String description;

    @Schema(description = "勋章图标URL", example = "https://example.com/medal/study-master.png")
    private String iconUrl;
}