package org.example.xueyu.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 伙伴积分排行榜表
 */
@Data
@TableName("partner_points_ranking")
@Schema(description = "伙伴积分排行榜实体")
public class PartnerPointsRanking {

    @TableId(type = IdType.AUTO)
    @Schema(description = "伙伴排行榜ID", example = "1")
    private Long id;

    @Schema(description = "赛季名称", example = "2024春季赛季")
    private String seasonName;

    @Schema(description = "伙伴对ID（关联partner_relation表组合）", example = "1001")
    private Long pairId;

    @Schema(description = "伙伴成员（JSON数组：[{\"personId\":\"xxx\",\"realName\":\"xxx\"},...]）", example = "[{\"personId\":\"2024091204005\",\"realName\":\"张三\"},{\"personId\":\"2024091204006\",\"realName\":\"李四\"}]")
    private String members;

    @Schema(description = "伙伴总积分", example = "3000")
    private Integer totalPoints;

    @Schema(description = "伙伴对排名", example = "1")
    @TableField("`rank`")
    private Integer rank;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}