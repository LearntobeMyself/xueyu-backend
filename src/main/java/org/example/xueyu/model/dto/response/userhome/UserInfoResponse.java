package org.example.xueyu.model.dto.response.userhome;

import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户个人信息响应体
 */
@Data
@Schema(description = "用户个人信息响应体")
public class UserInfoResponse {

    @Schema(description = "用户ID", example = "1001")
    private Long userId;

    @Schema(description = "学号/工号", example = "2024091204005")
    private String personId;

    @Schema(description = "真实姓名", example = "张三")
    private String realName;

    @Schema(description = "头像URL", example = "/api/uploads/avatar_1.png")
    private String avatar;

    @Schema(description = "手机号", example = "13800138000")
    private String phone;

    @Schema(description = "用户角色", example = "普通用户")
    private String role;

    @Schema(description = "信用分", example = "100")
    private Integer creditScore;

    @Schema(description = "注册时间", example = "2023-09-01T10:30:00")
    private LocalDateTime registerTime;

    @Schema(description = "用户偏好设置")
    private Preference preference;

    @Schema(description = "注册天数", example = "1000")
    private Integer daysSinceRegistration;

    @Schema(description = "当前赛季名称", example = "2024春季赛季")
    private String seasonName;

    @Schema(description = "赛季个人积分", example = "1250")
    private Integer personalPoints;

    @Schema(description = "个人排名", example = "3")
    @TableField("`rank`")
    private Integer rank;

    @Schema(description = "总学习天数", example = "29")
    private Integer totalStudyDays;

    @Schema(description = "勋章列表")
    private List<MedalInfo> medalList;

    /**
     * 用户偏好设置（内部类）
     * 从User实体中提取
     */
    @Data
    @Schema(description = "用户偏好设置")
    public static class Preference {

        @Schema(description = "偏好自习室类型", example = "[\"SILENT\", \"COMPUTER\"]")
        private List<String> roomTypes;

        @Schema(description = "偏好座位属性", example = "[\"hasPower\", \"hasWindow\"]")
        private List<String> seatFeatures;

        @Schema(description = "是否避开高峰时段", example = "true")
        private Boolean avoidPeakHours;

        @Schema(description = "单次预约最长时长（小时）", example = "4")
        private Integer maxReserveDuration;
    }

    /**
     * 勋章信息（内部类）
     * 从MedalAssignment和Medal实体中联合查询
     */
    @Data
    @Schema(description = "勋章信息")
    public static class MedalInfo {

        @Schema(description = "勋章ID", example = "101")
        private Long medalId;

        @Schema(description = "勋章名称", example = "每日坚持者")
        private String medalName;

        @Schema(description = "勋章描述", example = "连续30天每日打卡")
        private String description;

        @Schema(description = "勋章图标URL", example = "https://xueyu.space/medals/daily.png")
        private String iconUrl;

        @Schema(description = "分配时间", example = "2024-03-28T11:45:00")
        private LocalDateTime assignTime;
    }
}