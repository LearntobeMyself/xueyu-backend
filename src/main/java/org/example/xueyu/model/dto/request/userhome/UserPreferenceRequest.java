package org.example.xueyu.model.dto.request.userhome;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

import java.util.List;

/**
 * 设置预约偏好请求体
 */
@Data
@Schema(description = "设置预约偏好请求体")
public class UserPreferenceRequest {

    @Schema(description = "偏好自习室类型数组", example = "[\"SILENT\", \"COMPUTER\"]")
    private List<String> roomTypes;

    @Schema(description = "偏好座位属性数组", example = "[\"hasPower\", \"hasWindow\"]")
    private List<String> seatFeatures;

    @Schema(description = "是否避开高峰时段（10:00-12:00, 14:00-16:00）", example = "true")
    private Boolean avoidPeakHours;

    @Min(value = 1, message = "单次预约最长时长不能小于1小时")
    @Max(value = 6, message = "单次预约最长时长不能超过6小时")
    @Schema(description = "单次预约最长时间（小时，1-6）", example = "4")
    private Integer maxReserveDuration;
}