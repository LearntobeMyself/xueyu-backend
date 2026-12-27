package org.example.xueyu.model.dto.response.points;

import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 查询赛季积分与互促伙伴积分响应体
 */
@Data
@Schema(description = "查询赛季积分与互促伙伴积分响应体")
public class PointsPartnersResponse {

    @Schema(description = "赛季名称", example = "2024春季赛季")
    private String seasonName;

    @Schema(description = "个人积分", example = "1250")
    private Integer personalPoints;

    @Schema(description = "伙伴积分", example = "1300")
    private Integer partnerPoints;

    @Schema(description = "总积分", example = "2550")
    private Integer totalPoints;

    @Schema(description = "伙伴对排名", example = "3")
    private Integer pairRank;

    @Schema(description = "伙伴对排行榜")
    private List<LeaderboardItem> leaderboard;

    /**
     * 排行榜项（内部类）
     * 从PartnerPointsRanking和User实体中提取并拼接
     */
    @Data
    @Schema(description = "排行榜项")
    public static class LeaderboardItem {

        @Schema(description = "伙伴对ID", example = "1001")
        private Long pairId;

        @Schema(description = "成员列表")
        private List<MemberItem> members;

        @Schema(description = "总积分", example = "3000")
        private Integer totalPoints;

        @Schema(description = "排名", example = "1")
        @TableField("`rank`")
        private Integer rank;
    }

    /**
     * 成员信息项（内部类）
     * 从User实体中提取
     */
    @Data
    @Schema(description = "成员信息项")
    public static class MemberItem {

        @Schema(description = "学号/工号", example = "2024091204001")
        private String personId;

        @Schema(description = "真实姓名", example = "张三")
        private String realName;
    }
}