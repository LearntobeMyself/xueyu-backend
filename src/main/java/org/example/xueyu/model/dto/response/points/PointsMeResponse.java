package org.example.xueyu.model.dto.response.points;

import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 查询赛季名字和个人积分和排名和积分排行榜响应体
 */
@Data
@Schema(description = "查询赛季名字和个人积分和排名和积分排行榜响应体")
public class PointsMeResponse {

    @Schema(description = "赛季名称", example = "2024春季赛季")
    private String seasonName;

    @Schema(description = "个人积分", example = "1250")
    private Integer personalPoints;

    @Schema(description = "个人排名", example = "3")
    @TableField("`rank`")
    private Integer rank;

    @Schema(description = "积分排行榜")
    private List<LeaderboardItem> leaderboard;

    /**
     * 排行榜项（内部类）
     * 从PointsRanking和User实体中提取并拼接
     */
    @Data
    @Schema(description = "排行榜项")
    public static class LeaderboardItem {

        @Schema(description = "学号/工号", example = "2024091204005")
        private String personId;

        @Schema(description = "真实姓名", example = "张三")
        private String realName;

        @Schema(description = "积分", example = "1500")
        private Integer points;
    }
}