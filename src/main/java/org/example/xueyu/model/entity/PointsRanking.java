package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 个人积分排行榜表
 */
@Data
@TableName("points_ranking")
@Schema(description = "积分排行榜实体")
public class PointsRanking {

    @TableId(type = IdType.AUTO)
    @Schema(description = "排行榜ID", example = "1")
    private Long id;

    @Schema(description = "赛季名称", example = "2024春季赛季")
    private String seasonName;

    @Schema(description = "用户ID（13位数字）", example = "2024091204005")
    private String personId;

    @Schema(description = "赛季积分", example = "1500")
    private Integer points;

    @Schema(description = "个人排名", example = "1")
    @TableField("`rank`")
    private Integer rank;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}