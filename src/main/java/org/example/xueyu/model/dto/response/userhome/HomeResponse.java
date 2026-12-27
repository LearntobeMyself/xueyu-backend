package org.example.xueyu.model.dto.response.userhome;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 首页响应体
 */
@Data
@Schema(description = "首页响应体")
public class HomeResponse {

    @Schema(description = "每日名言", example = "成功不是将来才有的，而是从决定去做的那一刻起，持续累积而成。")
    private String quote;

    @Schema(description = "名言作者", example = "俞敏洪")
    private String author;

    @Schema(description = "用户真实姓名", example = "张三")
    private String realName;

    @Schema(description = "今日学习时长（小时）", example = "2.5")
    private Double todayStudyTime;

    @Schema(description = "今日番茄钟数量", example = "6")
    private Integer todayPomodoro;

    @Schema(description = "连续学习天数", example = "4")
    private Integer consecutiveDays;

    @Schema(description = "学习伙伴列表")
    private List<PartnerInfo> partnerList;

    /**
     * 学习伙伴信息（内部类）
     * 从PartnerRelation实体中查询并封装
     */
    @Data
    @Schema(description = "学习伙伴信息")
    public static class PartnerInfo {

        @Schema(description = "伙伴关系ID", example = "1001")
        private Long partnerId;

        @Schema(description = "伙伴学号/工号", example = "2024091204006")
        private String partnerPersonId;

        @Schema(description = "伙伴真实姓名", example = "李四")
        private String realName;

        @Schema(description = "当前最高优先级待办事项，若无IN_PROGRESS的待办则返回null", example = "复习英语")
        private String topPriority;

        @Schema(description = "座位编号，若不在自习室则返回null", example = "E区-01")
        private String seatCode;

        @Schema(description = "自习室名称，若不在自习室则返回null", example = "静音自习室")
        private String roomName;

        @Schema(description = "建立伙伴关系时间", example = "2024-03-28T10:30:00")
        private LocalDateTime createTime;
    }
}