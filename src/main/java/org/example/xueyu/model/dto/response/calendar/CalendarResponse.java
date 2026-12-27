package org.example.xueyu.model.dto.response.calendar;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 打卡日历响应体
 */
@Data
@Schema(description = "打卡日历响应体")
public class CalendarResponse {

    @Schema(description = "打卡日期列表", example = "[\"2024-03-25\", \"2024-03-26\", \"2024-03-27\", \"2024-03-28\"]")
    private List<String> dates;

    @Schema(description = "连续打卡天数", example = "4")
    private Integer consecutiveDays;
}